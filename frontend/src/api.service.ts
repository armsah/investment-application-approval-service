import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { Application, ApplicationPage, CreateApplication, Csrf, DecisionType, Reference, User } from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private csrf?: Csrf;

  async refreshCsrf(): Promise<void> {
    this.csrf = await firstValueFrom(this.http.get<Csrf>('/api/csrf'));
  }
  private headers(): HttpHeaders {
    if (!this.csrf) throw new Error('CSRF token not loaded. Refresh and retry.');
    return new HttpHeaders().set(this.csrf.headerName, this.csrf.token);
  }
  me() { return firstValueFrom(this.http.get<User>('/api/me')); }
  async login(username: string, password: string): Promise<User> {
    await this.refreshCsrf();
    const body = new HttpParams().set('username', username).set('password', password);
    await firstValueFrom(this.http.post('/api/login', body, { headers: this.headers() }));
    // Spring Security invalidates the old token after authentication.
    await this.refreshCsrf();
    return this.me();
  }
  async logout(): Promise<void> {
    await firstValueFrom(this.http.post('/api/logout', null, { headers: this.headers() }));
    this.csrf = undefined;
  }
  categories() { return firstValueFrom(this.http.get<Reference[]>('/api/categories')); }
  centers(category: number) {
    return firstValueFrom(this.http.get<Reference[]>(`/api/categories/${category}/cost-centers`));
  }
  list(status: string, page: number) {
    let params = new HttpParams().set('page', page).set('size', 10);
    if (status) params = params.set('status', status);
    return firstValueFrom(this.http.get<ApplicationPage>('/api/applications', { params }));
  }
  get(id: number) { return firstValueFrom(this.http.get<Application>(`/api/applications/${id}`)); }
  create(data: CreateApplication) {
    return firstValueFrom(this.http.post<Application>('/api/applications', data, { headers: this.headers() }));
  }
  decide(id: number, decision: DecisionType, comment: string) {
    return firstValueFrom(this.http.post<Application>(`/api/applications/${id}/decisions`,
      { decision, comment }, { headers: this.headers() }));
  }
}
