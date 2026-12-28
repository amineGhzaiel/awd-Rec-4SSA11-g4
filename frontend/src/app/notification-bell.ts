import { DatePipe } from '@angular/common';
import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { Api, Auth, Row, errorText } from './core';

/** Cloche du centre de notifications (notification-service, via la gateway commune). */
@Component({
  selector: 'app-notifications',
  imports: [DatePipe],
  template: `
    <button class="ghost light" (click)="toggle()" [attr.aria-expanded]="open()">
      Notifications @if (unread()) { <span class="count">{{ unread() }}</span> }
    </button>
    @if (open()) {
      <section class="panel" aria-label="Notifications">
        <div class="panel-head"><strong>Notifications</strong>
          @if (unread()) { <button class="link" (click)="run('PATCH', '/lues')">Tout marquer comme lu</button> }
        </div>
        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
        @for (n of items(); track n['id']) {
          <article [class.unread]="!n['lue']">
            <strong>{{ n['titre'] }}</strong><p>{{ n['message'] }}</p>
            <small>{{ n['dateCreation'] | date: 'dd/MM/yyyy HH:mm' }}</small>
            @if (!n['lue']) { <button class="link" (click)="run('PATCH', '/' + n['id'] + '/lue')">Marquer comme lue</button> }
            <button class="link danger" (click)="run('DELETE', '/' + n['id'])">Supprimer</button>
          </article>
        } @empty { @if (!error()) { <p class="hint">Aucune notification.</p> } }
      </section>
    }
  `,
  styles: `
    :host { position: relative; }
    .count { background: #fff; color: var(--accent); border-radius: 10px; padding: 0 7px; font-size: 12px; font-weight: 700; }
    .panel { position: absolute; right: 0; top: calc(100% + 8px); z-index: 9; width: min(360px, 88vw); max-height: 70vh; overflow-y: auto;
             background: #fff; color: var(--ink); border: 1px solid var(--line); border-radius: 8px; box-shadow: 0 8px 24px rgba(20, 28, 36, .18); padding: 12px 14px; }
    .panel-head { display: flex; justify-content: space-between; align-items: center; min-height: 32px; }
    article { border-top: 1px solid var(--line); padding: 10px 0; font-size: 14px; }
    article.unread { border-left: 3px solid var(--accent); padding-left: 10px; }
    article p { margin: 2px 0; }
    small { color: var(--soft); margin-right: 6px; }
    @media (max-width: 720px) { .panel { right: auto; left: 0; } }
  `,
})
export class NotificationBell implements OnInit, OnDestroy {
  private readonly api = inject(Api);
  private readonly auth = inject(Auth);
  readonly items = signal<Row[]>([]);
  readonly unread = signal(0);
  readonly open = signal(false);
  readonly error = signal('');
  private timer?: ReturnType<typeof setInterval>;

  ngOnInit() {
    this.refresh();
    this.timer = setInterval(() => this.refresh(), 15000);
  }

  ngOnDestroy() { clearInterval(this.timer); }

  toggle() {
    this.open.update(o => !o);
    this.refresh();
  }

  async run(method: string, path: string) {
    await this.call(async () => {
      await this.api.send(method, this.url(path));
      await this.load();
    });
  }

  private refresh() { return this.call(() => this.load()); }

  private async load() {
    this.unread.set((await this.api.send('GET', this.url('/non-lues'))).nombre);
    if (this.open()) this.items.set(await this.api.list(this.url('')));
  }

  /** Le centre de notifications en panne ne bloque pas le reste de l'application. */
  private async call(action: () => Promise<void>) {
    if (!this.auth.compte()) return;
    try {
      await action();
      this.error.set('');
    } catch (e) {
      this.error.set(errorText(e));
    }
  }

  private url(path: string) { return `/api/notifications${path}?destinataireId=${this.auth.compte()!.id}`; }
}
