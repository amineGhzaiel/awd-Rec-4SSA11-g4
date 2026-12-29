import { HttpClient } from '@angular/common/http';
import { Component, inject, input, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { Auth, Row, errorText } from './core';
import { FieldInput } from './field-input';
import { Field, opts } from './model';
import { PROJECT } from './project';

/** La connexion se fait sur la page de Keycloak ; l'inscription passe par le projet user. */
@Component({
  selector: 'app-login',
  imports: [FormsModule, FieldInput],
  template: `
    <form #form="ngForm" class="login" (ngSubmit)="submit(form)">
      <h1>{{ project.name }}</h1>
      <p class="hint">{{ project.tagline }}</p>
      @if (expired()) { <p class="notice">Votre session a expiré, reconnectez-vous.</p> }
      @if (auth.unavailable()) { <p class="error" role="alert">Le serveur de connexion (Keycloak) ne répond pas.</p> }
      @if (signup()) {
        @for (f of fields; track f.key) { <app-field [field]="f" [model]="model" /> }
        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
        <button class="primary wide" [disabled]="busy()">Créer mon compte</button>
        <button type="button" class="link" (click)="signup.set(false)">J'ai déjà un compte</button>
      } @else {
        <button type="button" class="primary wide" (click)="auth.login()">{{ auth.unavailable() ? 'Réessayer' : 'Se connecter' }}</button>
        <button type="button" class="link" (click)="signup.set(true)">Créer un compte</button>
      }
    </form>
  `,
})
export class Login {
  private readonly http = inject(HttpClient);
  readonly auth = inject(Auth);
  readonly project = PROJECT;
  readonly expired = input<string>();
  readonly signup = signal(false);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly model: Row = {};
  readonly fields: Field[] = [
    { key: 'nom', label: 'Nom', type: 'text', required: true },
    { key: 'prenom', label: 'Prénom', type: 'text', required: true },
    { key: 'role', label: 'Je suis', type: 'select', required: true, options: opts('CANDIDAT', 'RECRUTEUR') },
    { key: 'email', label: 'Email', type: 'email', required: true },
    { key: 'motDePasse', label: 'Mot de passe', type: 'password', required: true, help: 'Au moins 6 caractères.' },
  ];

  async submit(form: NgForm) {
    if (!this.signup()) return;
    if (form.invalid || this.model['motDePasse'].length < 6) {
      this.error.set('Remplissez tous les champs (*), avec un mot de passe d\'au moins 6 caractères.');
      return;
    }
    this.busy.set(true);
    this.error.set('');
    try {
      await firstValueFrom(this.http.post('/api/auth/register', this.model));
      this.auth.login(this.model['email']);
    } catch (e) {
      this.error.set(errorText(e));
      this.busy.set(false);
    }
  }
}
