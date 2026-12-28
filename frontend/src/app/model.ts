import { Api, Compte, Option, Row } from './core';

export interface Field {
  key: string;
  label: string;
  type: 'text' | 'email' | 'password' | 'textarea' | 'number' | 'select' | 'date' | 'datetime' | 'checkbox' | 'list';
  required?: boolean;
  /** Obligatoire à la création seulement (ex. mot de passe). */
  requiredOnCreate?: boolean;
  /** Modifiable à la création seulement. */
  createOnly?: boolean;
  options?: Option[];
  /** Options chargées depuis une API (autre projet compris). */
  load?: (api: Api, moi: Compte) => Promise<Option[]>;
  /** Champs de chaque ligne pour le type "list". */
  fields?: Field[];
  help?: string;
}

export interface Column { key: string; label: string; kind?: 'date' | 'badge' | 'bool' | 'count' | 'mono'; }

/** Action sur une ligne (publier, changer le statut...). Avec des champs, un formulaire s'ouvre. */
export interface Action {
  label: string;
  method: string;
  url: (row: Row, moi: Compte) => string;
  body?: (form: Row, moi: Compte) => unknown;
  fields?: Field[];
  show?: (row: Row) => boolean;
}

export interface Resource {
  key: string;
  title: string;
  singular: string;
  intro: string;
  listUrl: (moi: Compte) => string;
  columns: Column[];
  filters?: Field[];
  fields?: Field[];
  /** Absents : l'opération n'est pas proposée. */
  createUrl?: (moi: Compte) => string;
  updateUrl?: (row: Row, moi: Compte) => string;
  deleteUrl?: (row: Row, moi: Compte) => string;
  editable?: (row: Row) => boolean;
  deletable?: (row: Row) => boolean;
  /** Champs ajoutés au corps envoyé (ex. candidatId du compte connecté). */
  extra?: (moi: Compte) => Row;
  actions?: Action[];
  /** Sous-éléments affichés sous la ligne. */
  children?: { key: string; label: string; columns: Column[]; deleteUrl?: (child: Row) => string };
}

export interface Project {
  name: string;
  tagline: string;
  resources: Resource[];
  headers?: (moi: Compte) => Record<string, string>;
}

export const opts = (...values: string[]): Option[] => values.map(value => ({ value, label: value }));
