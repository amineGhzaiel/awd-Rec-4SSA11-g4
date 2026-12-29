import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { Api, Auth, Row, errorText } from './core';
import { FieldInput } from './field-input';
import { Action, Column, Field } from './model';
import { PROJECT } from './project';

interface Dialog { title: string; fields: Field[]; model: Row; creating: boolean; submit: (body: Row) => Promise<unknown>; done: string; }

/** Écran CRUD d'une ressource, décrit dans project.ts. */
@Component({
  selector: 'app-resource-page',
  imports: [DatePipe, FormsModule, FieldInput],
  template: `
    @let r = resource();
    <div class="head">
      <div><h1>{{ r.title }}</h1><p class="hint">{{ r.intro }}</p></div>
      <div class="tools">
        <button class="ghost" (click)="reload()">Actualiser</button>
        @if (r.createUrl) { <button class="primary" (click)="create()">Ajouter {{ r.singular }}</button> }
      </div>
    </div>

    @if (r.filters) {
      <form class="filters" #ff="ngForm" (ngSubmit)="reload()">
        @for (f of r.filters; track f) { <div><app-field [field]="f" [model]="filter" prefix="q-" /></div> }
        <button class="ghost">Filtrer</button>
      </form>
    }
    @if (notice()) { <p class="notice" role="status">{{ notice() }}</p> }
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }

    @if (loading()) { <p class="empty">Chargement…</p> }
    @else if (!rows().length) { <p class="empty">Rien à afficher pour le moment.</p> }
    @else {
      <div class="table-wrap"><table>
        <thead><tr>@for (c of r.columns; track c.key) { <th>{{ c.label }}</th> }<th class="right">Actions</th></tr></thead>
        <tbody>
          @for (row of rows(); track row['id']) {
            <tr>
              @for (c of r.columns; track c.key) { <td [attr.data-label]="c.label">
                @switch (c.kind) {
                  @case ('date') { {{ row[c.key] ? (row[c.key] | date: 'dd/MM/yyyy HH:mm') : '-' }} }
                  @case ('badge') { <span class="badge" [attr.data-v]="row[c.key]">{{ row[c.key] }}</span> }
                  @case ('bool') { {{ row[c.key] ? 'Oui' : 'Non' }} }
                  @case ('count') { {{ row[c.key]?.length ?? 0 }} }
                  @case ('mono') { <code>{{ row[c.key] }}</code> }
                  @default { {{ row[c.key] || '-' }} }
                }
              </td> }
              <td class="right actions">
                @for (a of actions(row); track a.label) { <button class="link" (click)="run(a, row)">{{ a.label }}</button> }
                @if (r.updateUrl && (r.editable?.(row) ?? true)) { <button class="link" (click)="edit(row)">Modifier</button> }
                @if (r.deleteUrl && (r.deletable?.(row) ?? true)) { <button class="link danger" (click)="remove(r.deleteUrl(row, moi()), row['id'])">Supprimer</button> }
              </td>
            </tr>
            @if (r.children; as ch) {
              @if (row[ch.key]?.length) {
                <tr class="children"><td [attr.colspan]="r.columns.length + 1">
                  <strong>{{ ch.label }}</strong>
                  @for (child of row[ch.key]; track child.id) {
                    <div class="child">
                      @for (c of ch.columns; track c.key) { <span>{{ c.label }} : {{ show(child, c) }}</span> }
                      @if (ch.deleteUrl) { <button class="link danger" (click)="remove(ch.deleteUrl(child))">Retirer</button> }
                    </div>
                  }
                </td></tr>
              }
            }
          }
        </tbody>
      </table></div>
    }

    @if (dialog(); as d) {
      <div class="overlay" (click)="dialog.set(null)">
        <form #form="ngForm" class="dialog" role="dialog" aria-modal="true" [attr.aria-label]="d.title" (click)="$event.stopPropagation()" (ngSubmit)="submit(form)" (keydown.escape)="dialog.set(null)">
          <h2>{{ d.title }}</h2>
          @for (f of d.fields; track f.key) { <app-field [field]="f" [model]="d.model" [creating]="d.creating" /> }
          @if (formError()) { <p class="error" role="alert">{{ formError() }}</p> }
          <div class="tools end">
            <button type="button" class="ghost" (click)="dialog.set(null)">Annuler</button>
            <button class="primary" [disabled]="busy()">{{ busy() ? 'Envoi…' : 'Enregistrer' }}</button>
          </div>
        </form>
      </div>
    }
  `,
})
export class ResourcePage {
  private readonly api = inject(Api);
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);
  /** Paramètre de route /:key */
  readonly key = input.required<string>();
  readonly resource = computed(() => PROJECT.resources.find(r => r.key === this.key()) ?? PROJECT.resources[0]);
  readonly rows = signal<Row[]>([]);
  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly formError = signal('');
  readonly notice = signal('');
  readonly dialog = signal<Dialog | null>(null);
  filter: Row = {};

  constructor() {
    effect(() => {
      this.resource();
      untracked(() => {
        this.filter = {};
        this.notice.set('');
        this.dialog.set(null);
        this.rows.set([]);
        this.reload();
      });
    });
  }

  moi() { return this.auth.compte()!; }
  actions(row: Row) { return (this.resource().actions ?? []).filter(a => a.show?.(row) ?? true); }

  show(row: Row, c: Column) {
    return c.kind === 'date' ? new Date(row[c.key]).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' }) : row[c.key];
  }

  async reload() {
    const r = this.resource();
    const query = Object.entries(this.filter).filter(([, v]) => v !== undefined && v !== null && v !== '')
      .map(([k, v]) => `${k}=${encodeURIComponent(v)}`).join('&');
    const url = r.listUrl(this.moi());
    this.loading.set(true);
    this.error.set('');
    try {
      const rows = await this.api.list(query ? url + (url.includes('?') ? '&' : '?') + query : url);
      if (r === this.resource()) this.rows.set(rows);
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.loading.set(false);
    }
  }

  create() {
    const r = this.resource();
    this.open({ title: `Ajouter ${r.singular}`, fields: r.fields!, model: {}, creating: true, done: 'Ajout enregistré.',
      submit: body => this.api.send('POST', r.createUrl!(this.moi()), { ...body, ...r.extra?.(this.moi()) }) });
  }

  edit(row: Row) {
    const r = this.resource();
    this.open({ title: `Modifier ${r.singular}`, fields: r.fields!, model: toForm(r.fields!, row), creating: false, done: 'Modification enregistrée.',
      submit: body => this.api.send('PUT', r.updateUrl!(row, this.moi()), body) });
  }

  run(a: Action, row: Row) {
    const send = (form: Row) => this.api.send(a.method, a.url(row, this.moi()), a.body?.(form, this.moi()));
    if (a.fields) this.open({ title: a.label, fields: a.fields, model: {}, creating: true, submit: send, done: 'Action effectuée.' });
    else this.attempt(() => send({}), 'Action effectuée.');
  }

  async remove(url: string, id?: string) {
    if (!confirm('Confirmer la suppression ?')) return;
    await this.attempt(() => this.api.send('DELETE', url), 'Suppression effectuée.');
    if (id === this.moi()?.id && !this.error()) {
      this.auth.clear();
      this.router.navigate(['/login']);
    }
  }

  async submit(form: NgForm) {
    const d = this.dialog()!;
    if (form.invalid) {
      form.control.markAllAsTouched();
      this.formError.set('Remplissez les champs obligatoires (*) avec des valeurs valides.');
      return;
    }
    this.busy.set(true);
    this.formError.set('');
    try {
      await d.submit(toBody(d.fields, d.model));
      this.dialog.set(null);
      this.notice.set(d.done);
      await this.reload();
    } catch (e) {
      this.formError.set(errorText(e));
    } finally {
      this.busy.set(false);
    }
  }

  private open(d: Dialog) {
    this.formError.set('');
    this.notice.set('');
    this.dialog.set(d);
  }

  private async attempt(call: () => Promise<unknown>, done: string) {
    this.notice.set('');
    this.error.set('');
    try {
      await call();
      await this.reload();
      this.notice.set(done);
    } catch (e) {
      this.error.set(errorText(e));
    }
  }
}

/** Valeurs de l'API -> formulaire (dates au format local des champs HTML). */
function toForm(fields: Field[], row: Row): Row {
  return Object.fromEntries(fields.map(f => {
    const v = row[f.key] ?? undefined;
    if (f.type === 'list') return [f.key, (v ?? []).map((x: Row) => toForm(f.fields!, x))];
    if (f.type === 'datetime' && v) {
      const d = new Date(v);
      return [f.key, new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16)];
    }
    return [f.key, v];
  }));
}

/** Formulaire -> corps JSON (dates ISO, champs vides retirés). */
function toBody(fields: Field[], model: Row): Row {
  const body: Row = {};
  for (const f of fields) {
    const v = model[f.key];
    if (f.type === 'list') body[f.key] = (v ?? []).map((x: Row) => toBody(f.fields!, x));
    else if (f.type === 'checkbox') body[f.key] = !!v;
    else if (v !== undefined && v !== null && v !== '') body[f.key] = f.type === 'datetime' ? new Date(v).toISOString() : v;
  }
  return body;
}
