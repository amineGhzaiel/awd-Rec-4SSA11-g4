import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet, Routes } from '@angular/router';
import { Auth, authGuard } from './core';
import { Login } from './login';
import { NotificationBell } from './notification-bell';
import { PROJECT } from './project';
import { ResourcePage } from './resource-page';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: '', pathMatch: 'full', redirectTo: PROJECT.resources[0].key },
  { path: ':key', component: ResourcePage, canActivate: [authGuard] },
];

@Component({
  selector: 'app-root',
  imports: [NotificationBell, RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    @if (auth.compte(); as c) {
      <header>
        <span class="brand">{{ project.name }}</span>
        <nav>@for (r of project.resources; track r.key) { <a [routerLink]="['/', r.key]" routerLinkActive="active">{{ r.title }}</a> }</nav>
        <span class="who">{{ c.prenom }} {{ c.nom }} <span class="badge" [attr.data-v]="c.role">{{ c.role }}</span></span>
        <app-notifications />
        <button class="ghost light" (click)="auth.logout()">Déconnexion</button>
      </header>
    }
    <main><router-outlet /></main>
  `,
})
export class App {
  readonly auth = inject(Auth);
  readonly project = PROJECT;
}
