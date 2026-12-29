import { Project } from './model';

/** Écrans de ce frontend : une entrée par ressource REST. */
export const PROJECT: Project = {
  name: 'JobBoard - Favoris',
  tagline: "Listes d'annonces sauvegardées",
  headers: moi => ({ 'X-User-Id': moi.id }),
  resources: [{
    key: 'listes', title: 'Mes listes', singular: 'une liste', intro: 'Rangez les annonces publiées dans vos listes.',
    listUrl: () => '/api/listes?size=50',
    columns: [
      { key: 'nom', label: 'Nom' }, { key: 'nombreFavoris', label: 'Annonces' }, { key: 'dateCreation', label: 'Créée le', kind: 'date' },
    ],
    fields: [{ key: 'nom', label: 'Nom de la liste', type: 'text', required: true }],
    createUrl: () => '/api/listes',
    actions: [{
      label: 'Ajouter une annonce', method: 'POST', url: r => `/api/listes/${r['id']}/favoris`, body: form => form,
      fields: [{ key: 'annonceId', label: 'Annonce', type: 'select', required: true,
        load: async api => (await api.list('/api/annonces?size=50')).map(a => ({ value: a['id'], label: `${a['titre']} - ${a['ville']}` })) }],
    }],
    children: {
      key: 'favoris', label: 'Annonces de la liste', deleteUrl: f => `/api/favoris/${f['id']}`,
      columns: [{ key: 'annonceId', label: 'Annonce n°' }, { key: 'dateAjout', label: 'Ajoutée le', kind: 'date' }],
    },
  }],
};
