import { Project, opts } from './model';

/** Écrans de ce frontend : une entrée par ressource REST. */
export const PROJECT: Project = {
  name: 'JobBoard - Candidatures',
  tagline: 'Dépôt et suivi des candidatures',
  resources: [{
    key: 'candidatures', title: 'Candidatures', singular: 'une candidature',
    intro: 'Un candidat voit ses candidatures, un recruteur celles reçues sur ses annonces.',
    listUrl: moi => `/api/candidatures?${moi.role === 'RECRUTEUR' ? 'recruteurId' : 'candidatId'}=${moi.id}`,
    columns: [
      { key: 'annonceId', label: 'Annonce n°' }, { key: 'candidatId', label: 'Candidat', kind: 'mono' },
      { key: 'cvId', label: 'CV', kind: 'mono' }, { key: 'statut', label: 'Statut', kind: 'badge' },
    ],
    fields: [
      { key: 'annonceId', label: 'Annonce', type: 'select', required: true,
        load: async api => (await api.list('/api/annonces?size=50')).map(a => ({ value: a['id'], label: `${a['titre']} - ${a['ville']}` })) },
      { key: 'cvId', label: 'Version de CV', type: 'select', required: true, help: 'Les CV se créent dans le frontend Dossiers.',
        load: async (api, moi) => {
          const dossier = (await api.list('/api/dossiers-candidats')).find(d => d['compteId'] === moi.id);
          if (!dossier) return [];
          return (await api.list(`/api/versions-cv?dossierId=${dossier['id']}`))
            .map(v => ({ value: v['id'], label: `v${v['numero']} - ${v['titre'] || v['objet']}` }));
        } },
    ],
    extra: moi => ({ candidatId: moi.id }),
    createUrl: () => '/api/candidatures',
    deleteUrl: r => `/api/candidatures/${r['id']}`,
    actions: [{
      label: 'Changer le statut', method: 'PATCH', url: r => `/api/candidatures/${r['id']}/statut`,
      body: (form, moi) => ({ ...form, auteurId: moi.id }),
      fields: [{ key: 'statut', label: 'Nouveau statut', type: 'select', required: true,
        options: opts('EN_COURS', 'ENTRETIEN', 'ACCEPTE', 'REFUSE', 'RETIRE') }],
    }],
    children: { key: 'historique', label: 'Historique', columns: [{ key: 'statut', label: 'Statut' }, { key: 'date', label: 'Le', kind: 'date' }] },
  }],
};
