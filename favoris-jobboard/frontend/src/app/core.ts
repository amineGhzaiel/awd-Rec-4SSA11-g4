import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import Keycloak from 'keycloak-js';
import { catchError, firstValueFrom, from, switchMap, throwError } from 'rxjs';
import { PROJECT } from './project';

export interface Compte { id: string; nom: string; prenom: string; email: string; role: 'CANDIDAT' | 'RECRUTEUR'; }
export interface Session { token: string; compte: Compte; }
export type Row = Record<string, any>;
export interface Option { value: any; label: string; }

/** Session Keycloak, commune aux six frontends : une seule connexion suffit pour tous. */
@Injectable({ providedIn: 'root' })
export class Auth {
  private kc!: Keycloak;
  readonly session = signal<Session | null>(null);
  readonly compte = computed(() => this.session()?.compte ?? null);
  readonly unavailable = signal(false);

  /** Appelé avant l'affichage : reprend la session Keycloak si elle existe déjà. */
  async init() {
    // Adresse fournie par serve.mjs ; "npm start" utilise la valeur par défaut
    const config = await fetch('/config.json').then(r => r.json()).catch(() => ({}));
    this.kc = new Keycloak({ url: config.keycloakUrl ?? 'http://localhost:8098', realm: 'jobboard', clientId: 'jobboard-frontend' });
    this.kc.onAuthRefreshSuccess = () => this.sync();
    try {
      await this.kc.init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false,
        silentCheckSsoRedirectUri: `${location.origin}/silent-check-sso.html` });
      this.sync();
    } catch {
      this.unavailable.set(true);
    }
  }

  login(email?: string) {
    if (this.unavailable()) location.reload();
    else this.kc.login({ redirectUri: `${location.origin}/`, loginHint: email });
  }

  logout() { this.kc.logout({ redirectUri: `${location.origin}/login` }); }

  /** Oublie la session locale (compte supprimé ou session expirée). */
  clear() {
    this.kc.clearToken();
    this.session.set(null);
  }

  /** Token valable au moins 30 secondes, renouvelé si besoin. */
  async token(): Promise<string | undefined> {
    if (this.session()) await this.kc.updateToken(30).catch(() => this.clear());
    return this.session()?.token;
  }

  private sync() {
    const t = this.kc.tokenParsed;
    this.session.set(!this.kc.token || !t ? null : { token: this.kc.token, compte: {
      id: t.sub!, nom: t['family_name'], prenom: t['given_name'], email: t['email'],
      role: t.realm_access?.roles.includes('RECRUTEUR') ? 'RECRUTEUR' : 'CANDIDAT' } });
  }
}

/** Appels REST. Les listes paginées (contenu / content) sont ramenées à un tableau. */
@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);

  send(method: string, url: string, body?: unknown) {
    return firstValueFrom(this.http.request<any>(method, url, { body }));
  }

  async list(url: string): Promise<Row[]> {
    const r = await this.send('GET', url);
    return Array.isArray(r) ? r : (r?.contenu ?? r?.content ?? []);
  }
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(Auth);
  const router = inject(Router);
  if (req.url.startsWith('/api/auth')) return next(req);
  return from(auth.token()).pipe(
    switchMap(token => next(token
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}`, ...PROJECT.headers?.(auth.compte()!) } })
      : req)),
    catchError((e: HttpErrorResponse) => {
      if (e.status === 401) {
        auth.clear();
        router.navigate(['/login'], { queryParams: { expired: 1 } });
      }
      return throwError(() => e);
    }));
};

export const authGuard: CanActivateFn = () => !!inject(Auth).session() || inject(Router).createUrlTree(['/login']);

/** Message lisible, quel que soit le format d'erreur du microservice. */
export function errorText(e: unknown): string {
  if (!(e instanceof HttpErrorResponse)) return String((e as Error)?.message ?? e);
  if (e.status === 0) return 'Serveur injoignable.';
  const b = typeof e.error === 'object' ? e.error : null;
  const champs = b?.errors && !Array.isArray(b.errors) ? Object.values(b.errors) : (b?.details ?? []);
  const texte = [b?.message ?? b?.detail, ...champs].filter(Boolean).join(' - ');
  return texte || ({ 400: 'Données invalides.', 401: 'Session expirée, reconnectez-vous.', 403: 'Accès interdit.', 404: 'Introuvable.',
    409: 'Conflit : cet élément existe déjà.', 503: 'Service indisponible, réessayez dans quelques secondes.' } as Record<number, string>)[e.status]
    || `Erreur ${e.status}`;
}
