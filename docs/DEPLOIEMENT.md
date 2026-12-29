# Déploiement et exécution

## 1. Avec Docker Compose (recommandé)

Prérequis : Docker Desktop (ou Docker Engine + Compose v2).

```bash
cp .env.example .env        # facultatif : personnaliser mots de passe / port
docker compose up --build
```

* `db` : MySQL 8.4, volume nommé `mysql_data` (les données survivent aux redémarrages).
* `back` : application Spring Boot — API REST et pages SSR (image multi-étapes : compilation Maven, puis JRE 21 seul,
  utilisateur non privilégié). Il attend que MySQL soit « healthy » ; son `HEALTHCHECK` interroge `/actuator/health`.
  Il est publié sur le port 8080 (`BACK_PORT`).
* `front` : Tomcat 11 — sert seulement les fichiers de l'interface CSR (`/csr/`), sur le port 3000 (`FRONT_PORT`).
  Le navigateur appelle ensuite l'API directement sur le port 8080 ; le back l'autorise par CORS (`CORS_ORIGINS`).
  Si `BACK_PORT` change, modifier aussi l'adresse de l'API dans `frontend/public/csr/csr.js`.
* Le SSR ne passe pas par `front` : après `docker compose stop front`, le SSR et l'API fonctionnent toujours sur le port 8080 ;
  seule l'interface CSR est coupée. La base n'est jamais publiée.
* Réseaux : `web` pour `front` et `back`, `donnees` pour `back` et `db`. Le front ne peut donc pas joindre la base.
* SSR : <http://localhost:8080> — CSR : <http://localhost:3000/csr/index.html>
* Arrêt : `docker compose down` (ajouter `-v` pour supprimer aussi la base).

> Mise à jour depuis l'ancienne version à 2 conteneurs : `docker compose up --build -d --remove-orphans`
> supprime l'ancien conteneur `stages-app`. Le volume `mysql_data` est réutilisé, les données sont conservées.

Au premier démarrage (base vide), les comptes et données de démonstration sont créés
(`app.seed.enabled=true`, voir [TRAVAIL_EQUIPE.md](TRAVAIL_EQUIPE.md)). Pour une vraie mise en production,
mettre `APP_SEED_ENABLED=false` et changer `JWT_SECRET`.

## 2. Sans Docker

Commandes à lancer depuis `backend/`. Avec les profils `h2` et `dev`, le back sert aussi l'interface CSR
du dossier `frontend/` (<http://localhost:8080/csr/index.html>), puisque le conteneur front n'est pas lancé.

| Mode | Commande | Base |
|------|----------|------|
| Démonstration rapide | `mvnw spring-boot:run -Dspring-boot.run.profiles=h2` | H2 en mémoire |
| MySQL local | `mvnw spring-boot:run -Dspring-boot.run.profiles=dev` | MySQL `localhost:3306`, base `gestion_stages` créée automatiquement |
| Jar (sans l'interface CSR) | `mvnw clean package` puis `java -jar target/gestion-stages-1.0.0.jar` | idem |

Variables d'environnement reconnues : `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ORIGINS`.

## 3. Tests

```bash
cd backend
mvnw test        # H2 en mémoire, aucune base externe nécessaire
```
