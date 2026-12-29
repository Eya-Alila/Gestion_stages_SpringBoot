# Gestion des stages et du suivi des étudiants

Mini-projet **Architectures logicielles évoluées : Framework Spring** (IIT, A.U. 2026/2027).

Application Spring Boot permettant à un établissement universitaire de gérer les étudiants en stage,
les entreprises d'accueil, les enseignants encadrants et les étapes du suivi des stages.

* **SSR** : interface web Spring MVC + Thymeleaf (connexion par formulaire, session) — `/`
* **API REST** sécurisée par **JWT** (stateless) — `/api/**`
* **CSR** : interface JavaScript qui consomme l'API REST — `/csr/index.html`, servie par Tomcat
* **Persistance** : Spring Data JPA / Hibernate sur MySQL (H2 pour le profil `h2` et les tests)
* **Déploiement** : Docker Compose, 3 conteneurs (front, back, base)

## Architecture

```
SSR : navigateur ──► back (Spring Boot, port 8080) ──► db (MySQL)
                     pages Thymeleaf, session

CSR : navigateur ──► front (Tomcat, port 3000)         1. charge la page /csr/
      navigateur ──► back (/api, port 8080) ──► db     2. demande les données (JWT, CORS)
```

| Dossier | Conteneur | Contenu |
|---------|-----------|---------|
| `frontend/` | `stages-front` | Interface CSR servie par Tomcat 11 |
| `backend/` | `stages-back` | Application Spring Boot : API REST, pages SSR, métier, persistance |
| — | `stages-mysql` | Image officielle MySQL 8.4, volume `mysql_data` |

Les pages SSR restent dans le back, car c'est Spring Boot qui les génère avec Thymeleaf.
Elles ne passent pas par le front : si `stages-front` est arrêté, le SSR continue de fonctionner.
Le Tomcat du back est intégré à Spring Boot ; celui du front sert seulement les fichiers de l'interface CSR.

## Technologies

Java 21 · Spring Boot 4.0.9 · Spring MVC · Spring Data JPA · Thymeleaf · Spring Security 7 (formulaire + JWT) ·
Bean Validation · MySQL 8 · H2 · Tomcat 11 · Docker · Maven.

## Prérequis

* JDK 21, Maven (ou le wrapper `mvnw`)
* MySQL 8 **ou** Docker, **ou** rien du tout (profil `h2`)

## Démarrage rapide

```bash
# 1) Avec Docker (front + back + MySQL), depuis la racine du projet
docker compose up --build

# 2) Sans Docker ni MySQL (base H2 en mémoire)
cd backend
mvnw spring-boot:run -Dspring-boot.run.profiles=h2

# 3) Sans Docker, avec MySQL local (base "gestion_stages" créée automatiquement, root sans mot de passe)
cd backend
mvnw spring-boot:run -Dspring-boot.run.profiles=dev
#    variables possibles : DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET
```

Avec Docker : SSR <http://localhost:8080>, CSR <http://localhost:3000/csr/index.html>.
Sans Docker : SSR <http://localhost:8080>, CSR <http://localhost:8080/csr/index.html>.
Comptes de démonstration dans [docs/TRAVAIL_EQUIPE.md](docs/TRAVAIL_EQUIPE.md).

## Tests

```bash
cd backend
mvnw test
```

## Organisation de l'équipe

| Partie | Branche | Contenu |
|--------|---------|---------|
| SSR | `feature/ssr` | Pages Thymeleaf, contrôleurs MVC, formulaires, sécurité par session |
| API REST et CSR | `feature/api-rest-csr` | Contrôleurs REST, DTO, JWT, interface CSR, tests de l'API |
| Métier et persistance | `feature/metier-persistance` | Entités JPA, repositories, services, tests de persistance |

Chaque partie arrive dans `main` par une Pull Request.

## Comptes de démonstration

| Rôle | Email | Mot de passe |
|------|-------|--------------|
| Administrateur | `admin@iit.tn` | `admin123` |
| Enseignant | `sami.bensalah@iit.tn` | `ens123` |
| Étudiant | `yassine.gharbi@iit.tn` | `etu123` |
