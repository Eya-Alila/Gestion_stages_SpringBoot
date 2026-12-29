# API REST (Étudiant 2)

Base : `http://localhost:8080/api` — format JSON — authentification **JWT** (stateless).

## Authentification

```http
POST /api/auth/login
Content-Type: application/json

{ "email": "admin@iit.tn", "motDePasse": "admin123" }
```

Réponse `200` : `{ "token": "eyJ...", "type": "Bearer", "expireLe": "...", "email": "...", "nomComplet": "...", "role": "ADMIN" }`.
Les appels suivants portent l'en-tête `Authorization: Bearer <token>`. Le jeton (HS256) contient le sujet (email) et le claim `roles`.

| Méthode | Chemin | Description |
|---------|--------|-------------|
| POST | `/api/auth/login` | Obtenir un jeton (public) |
| GET | `/api/auth/me` | Utilisateur courant |

## Administrateur pédagogique — rôle `ADMIN`

| Méthode | Chemin | Description |
|---------|--------|-------------|
| GET / POST | `/api/admin/etudiants` | Lister / créer un étudiant |
| GET / PUT / DELETE | `/api/admin/etudiants/{id}` | Consulter / modifier / supprimer |
| PUT | `/api/admin/etudiants/{id}/encadrant` | **Affecter** un enseignant (`{"enseignantId": 2}`, `null` pour retirer) |
| GET / POST | `/api/admin/enseignants` | Lister / créer un enseignant |
| GET / PUT / DELETE | `/api/admin/enseignants/{id}` | Consulter / modifier / supprimer |
| GET | `/api/admin/enseignants/{id}/etudiants` | Étudiants affectés à l'enseignant |
| GET / POST | `/api/admin/entreprises` | Lister / créer une entreprise |
| GET / PUT / DELETE | `/api/admin/entreprises/{id}` | Consulter / modifier / supprimer |
| GET / POST | `/api/admin/stages` | Lister / créer un stage |
| GET / PUT / DELETE | `/api/admin/stages/{id}` | Consulter / modifier / supprimer |
| PATCH | `/api/admin/stages/{id}/statut` | Changer le statut (`PLANIFIE`, `EN_COURS`, `TERMINE`, `ANNULE`) |
| GET | `/api/admin/stages/{id}/suivi` | Étapes, livrables, réunions, observations |
| GET | `/api/admin/statistiques` | Statistiques des stages |

## Enseignant encadrant — rôle `ENSEIGNANT`

Chaque ressource est limitée aux stages des étudiants **affectés à cet enseignant** (sinon `403`).

| Méthode | Chemin | Description |
|---------|--------|-------------|
| GET | `/api/enseignant/etudiants` | Mes étudiants affectés |
| GET | `/api/enseignant/stages` | Stages de mes étudiants |
| GET | `/api/enseignant/stages/{id}/suivi` | Suivi complet d'un stage |
| POST | `/api/enseignant/stages/{id}/etapes` | Définir une étape de progression |
| PUT / DELETE | `/api/enseignant/etapes/{id}` | Modifier / supprimer une étape |
| GET | `/api/enseignant/etapes/a-valider` | Étapes soumises, en attente de décision |
| PUT | `/api/enseignant/etapes/{id}/validation` | **Valider / refuser** une étape (`{"accepte": true, "commentaire": "..."}`) |
| GET / POST | `/api/enseignant/stages/{id}/reunions` | Lister / **planifier** une réunion de suivi |
| GET | `/api/enseignant/reunions/prochaines` | Mes prochaines réunions |
| PUT / DELETE | `/api/enseignant/reunions/{id}` | Modifier (compte rendu, statut) / supprimer |
| POST | `/api/enseignant/stages/{id}/observations` | Ajouter une **observation** ou **recommandation** |
| DELETE | `/api/enseignant/observations/{id}` | Supprimer (auteur uniquement) |

## Étudiant stagiaire — rôle `ETUDIANT`

| Méthode | Chemin | Description |
|---------|--------|-------------|
| GET | `/api/etudiant/stage` | Informations et suivi de mon stage courant |
| GET | `/api/etudiant/stages` | Tous mes stages |
| GET | `/api/etudiant/observations` | Observations / recommandations de mon encadrant |
| PUT | `/api/etudiant/etapes/{id}/avancement` | **Déclarer l'avancement** (`{"avancement": 60, "commentaire": "...", "soumettre": false}`) |
| POST | `/api/etudiant/stages/{id}/livrables` | **Déposer** un livrable (`{"titre": "...", "lien": "https://...", "etapeId": 1}`) |
| DELETE | `/api/etudiant/livrables/{id}` | Supprimer un de mes livrables |

## Codes de retour et gestion des erreurs

Les erreurs sont renvoyées en `application/problem+json` (RFC 9457) :

| Code | Cas | Exemple |
|------|-----|---------|
| `400` | Validation Bean Validation ou JSON mal formé | `{"title":"Données invalides","erreurs":{"email":"Email invalide"}}` |
| `401` | Jeton absent / invalide / expiré, mauvais identifiants | |
| `403` | Rôle insuffisant, ou stage d'un autre encadrant / étudiant | |
| `404` | Ressource inconnue | `"Etudiant introuvable (id = 99)"` |
| `409` | Règle métier violée | doublon d'email, étape déjà validée, entreprise avec des stages... |
| `201` / `204` | Création / suppression réussie | |

## Exemple complet (curl)

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"yassine.gharbi@iit.tn","motDePasse":"etu123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -H "Authorization: Bearer $TOKEN" localhost:8080/api/etudiant/stage
curl -X PUT -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"avancement":70,"commentaire":"API terminée","soumettre":false}' localhost:8080/api/etudiant/etapes/3/avancement
```

## Interface CSR

`http://localhost:3000/csr/index.html` (port 8080 sans Docker) : application JavaScript (dossier `frontend/public/csr/`, servie par le Tomcat du conteneur front) qui consomme cette API
avec `fetch` et conserve le jeton dans `sessionStorage`.

La page (port 3000) et l'API (port 8080) ont deux origines différentes : le back autorise celle du front par **CORS**
(`app.cors.origins`, variable `CORS_ORIGINS`).
