import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';

@Component({
  selector: 'app-root',
  standalone: true,
  template: '<h1>Investment Application Approval Service</h1>'
})
class AppComponent {}

bootstrapApplication(AppComponent).catch(console.error);