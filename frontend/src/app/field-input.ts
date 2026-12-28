import { Component, OnInit, inject, input, signal } from '@angular/core';
import { ControlContainer, FormsModule, NgForm } from '@angular/forms';
import { Api, Auth, Option, Row, errorText } from './core';
import { Field } from './model';

/** Un champ de formulaire ; le type "list" affiche une ligne répétable de sous-champs. */
@Component({
  selector: 'app-field',
  imports: [FormsModule],
  viewProviders: [{ provide: ControlContainer, useExisting: NgForm }],
  template: `
    @let f = field();
    @let m = model();
    @let id = prefix() + f.key;
    @if (f.type === 'list') {
      <fieldset>
        <legend>{{ f.label }}</legend>
        @for (item of m[f.key]; track item; let i = $index) {
          <div class="list-row">
            @for (sub of f.fields; track sub.key) {
              <app-field [field]="sub" [model]="item" [creating]="true" [prefix]="id + '-' + uid(item) + '-'" />
            }
            <button type="button" class="link danger" (click)="m[f.key].splice(i, 1)">Retirer</button>
          </div>
        } @empty { <p class="hint">Aucun élément.</p> }
        <button type="button" class="ghost" (click)="add()">+ Ajouter</button>
      </fieldset>
    } @else if (f.type === 'checkbox') {
      <label class="check"><input type="checkbox" [id]="id" [name]="id" [(ngModel)]="m[f.key]"> {{ f.label }}</label>
    } @else {
      <label [for]="id">{{ f.label }}@if (required()) { <span class="req">*</span> }</label>
      @switch (f.type) {
        @case ('select') {
          <select [id]="id" [name]="id" [(ngModel)]="m[f.key]" [required]="required()" [disabled]="locked()">
            <option [ngValue]="undefined">{{ loading() ? 'Chargement…' : 'Choisir…' }}</option>
            @for (o of options(); track o.value) { <option [ngValue]="o.value">{{ o.label }}</option> }
          </select>
          @if (!loading() && !options().length) { <p class="hint">{{ error() || 'Aucun choix disponible.' }}</p> }
        }
        @case ('textarea') {
          <textarea rows="4" [id]="id" [name]="id" [(ngModel)]="m[f.key]" [required]="required()" [disabled]="locked()"></textarea>
        }
        @default {
          <input [type]="f.type === 'datetime' ? 'datetime-local' : f.type" [id]="id" [name]="id" [(ngModel)]="m[f.key]"
                 [required]="required()" [disabled]="locked()" [email]="f.type === 'email'">
        }
      }
    }
    @if (f.help) { <p class="hint">{{ f.help }}</p> }
  `,
})
export class FieldInput implements OnInit {
  private static next = 0;
  private static readonly ids = new WeakMap<object, number>();
  private readonly api = inject(Api);
  private readonly auth = inject(Auth);
  readonly field = input.required<Field>();
  readonly model = input.required<Row>();
  readonly creating = input(true);
  readonly prefix = input('f-');
  readonly options = signal<Option[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');

  async ngOnInit() {
    const f = this.field();
    if (f.type === 'list') this.model()[f.key] ??= [];
    this.options.set(f.options ?? []);
    if (!f.load) return;
    this.loading.set(true);
    try {
      this.options.set(await f.load(this.api, this.auth.compte()!));
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.loading.set(false);
    }
  }

  required() { return !!(this.field().required || (this.field().requiredOnCreate && this.creating())); }
  locked() { return !!this.field().createOnly && !this.creating(); }
  add() { this.model()[this.field().key].push({}); }

  /** Identifiant stable par ligne : deux lignes n'ont jamais le même nom de champ. */
  uid(item: object) {
    if (!FieldInput.ids.has(item)) FieldInput.ids.set(item, FieldInput.next++);
    return FieldInput.ids.get(item);
  }
}
