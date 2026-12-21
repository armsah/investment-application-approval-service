import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from './api.service';
import { Application, ApplicationPage, CreateApplication, DecisionType, Reference, User } from './models';

const initialForm = (): CreateApplication => ({
  title: '', description: '', amount: null, currency: 'EUR', categoryId: null, costCenterId: null
});

@Component({
  selector: 'app-root', standalone: true, imports: [CommonModule, FormsModule],
  templateUrl: './app.component.html'
})
export class AppComponent implements OnInit {
  private api = inject(ApiService);
  user?: User;
  username = ''; password = ''; error = ''; notice = '';
  busy = false; ready = false; filter = ''; page = 0;
  result?: ApplicationPage; selected?: Application;
  categories: Reference[] = []; centers: Reference[] = [];
  form = initialForm(); comment = ''; showCreate = false;
  get requester() { return this.user?.roles.includes('ROLE_REQUESTER') ?? false; }
  get approver() { return this.user?.roles.includes('ROLE_APPROVER') ?? false; }
  get mayDecide() {
    return this.approver && this.selected?.status === 'PENDING' &&
      this.selected.requester !== this.user?.username &&
      !this.selected.decisions.some(d => d.approver === this.user?.username);
  }

  async ngOnInit() {
    try {
      this.user = await this.api.me();
      await this.api.refreshCsrf();
      await this.loadWorkspace();
    } catch (e) {
      this.user = undefined;
      if (!(e instanceof HttpErrorResponse && e.status === 401)) this.showError(e);
    } finally { this.ready = true; }
  }

  private showError(e: unknown) {
    if (e instanceof HttpErrorResponse) {
      const details = e.error?.errors;
      this.error = Array.isArray(details) ? details.join('; ') :
        e.error?.detail ?? (e.status === 401 ? 'Authentication required or invalid credentials.' :
          e.status === 403 ? 'Action forbidden or session expired. Refresh and sign in again.' :
          e.status === 409 ? 'Another decision may already have finalized this application. Refresh its details.' :
          `Request failed (${e.status || 'network error'}).`);
    } else this.error = e instanceof Error ? e.message : 'Unexpected error.';
  }

  private async run(task: () => Promise<void>) {
    if (this.busy) return;
    this.busy = true; this.error = ''; this.notice = '';
    try { await task(); } catch (e) { this.showError(e); }
    finally { this.busy = false; }
  }

  private async loadWorkspace() {
    this.page = 0; this.filter = ''; this.selected = undefined;
    this.result = await this.api.list(this.filter, this.page);
    this.categories = await this.api.categories();
  }

  login() {
    return this.run(async () => {
      try { this.user = await this.api.login(this.username, this.password); }
      finally { this.password = ''; }
      await this.loadWorkspace();
    });
  }
  logout() {
    return this.run(async () => {
      await this.api.logout(); this.user = undefined; this.result = undefined; this.selected = undefined;
      this.form = initialForm(); this.showCreate = false; this.centers = []; this.comment = '';
    });
  }
  changeCategory() {
    this.form.costCenterId = null; this.centers = [];
    const id = this.form.categoryId;
    if (id === null) return;
    return this.run(async () => {
      const centers = await this.api.centers(id);
      if (this.form.categoryId === id) this.centers = centers;
    });
  }
  refresh(reset = false) {
    return this.run(async () => {
      if (reset) this.page = 0;
      this.result = await this.api.list(this.filter, this.page);
      if (this.selected) this.selected = await this.api.get(this.selected.id);
    });
  }
  move(delta: number) {
    this.page += delta; return this.refresh();
  }
  open(id: number) {
    return this.run(async () => { this.selected = await this.api.get(id); this.comment = ''; });
  }
  create() {
    return this.run(async () => {
      if (this.form.amount === null || this.form.categoryId === null || this.form.costCenterId === null)
        throw new Error('Complete the required fields.');
      this.selected = await this.api.create(this.form);
      this.form = initialForm(); this.centers = []; this.showCreate = false;
      this.filter = ''; this.page = 0;
      this.result = await this.api.list('', 0);
      this.notice = 'Application submitted.';
    });
  }
  decide(choice: DecisionType) {
    return this.run(async () => {
      if (!this.selected || !this.mayDecide) return;
      this.selected = await this.api.decide(this.selected.id, choice, this.comment);
      this.comment = '';
      this.result = await this.api.list(this.filter, this.page);
      this.notice = 'Decision recorded.';
    });
  }
}
