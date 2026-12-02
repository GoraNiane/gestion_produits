# API REST Sécurisée — Gestion des Produits et Utilisateurs

API REST JSON réalisée avec **Spring Boot**, **Spring Security (JWT HS256)**, **Spring Data JPA**, **PostgreSQL** et **Swagger UI (OpenAPI 3)**.

---

## 1. Versions et stack technique

| Composant | Version | Rôle |
| --- | --- | --- |
| Java (JDK) | `17` | Langage et compilation (`<java.version>17</java.version>`) |
| Spring Boot | `3.3.5` | Framework applicatif (`spring-boot-starter-parent`) |
| Maven (Wrapper) | `3.10.2` | Build et gestion des dépendances (`./mvnw` / `mvnw.cmd`) |
| Spring Web | `6.1.14` (via Boot `3.3.5`) | Contrôleurs REST JSON |
| Spring Security | `6.3.4` (via Boot `3.3.5`) | Sécurité stateless, filtres JWT, hachage BCrypt |
| Spring Data JPA / Hibernate | `3.3.5` / `6.5.3.Final` | Persistance ORM et repositories |
| PostgreSQL JDBC Driver | `42.7.4` | Connexion à PostgreSQL |
| JJWT (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) | `0.12.6` | Génération et validation des jetons JWT (HS256) |
| Springdoc OpenAPI (`springdoc-openapi-starter-webmvc-ui`) | `2.6.0` | Documentation OpenAPI 3 et interface Swagger UI |
| JUnit / Spring Boot Test / Spring Security Test | via Boot `3.3.5` | Tests unitaires et d'intégration |

---

## 2. Préparation de PostgreSQL

Avec un compte d'administration PostgreSQL (par exemple `postgres`), créez :
- le rôle applicatif restreint `tp_api` (non superutilisateur, sans `CREATEDB` ni `CREATEROLE`) ;
- la base `tp_rest` (démonstration / exécution) dont `tp_api` est propriétaire ;
- une base séparée `tp_rest_test` pour les tests d'intégration PostgreSQL.

Un script reproductible est fourni dans [`scripts/init-db.sql`](scripts/init-db.sql).

```sql
-- Exécuter en tant que superutilisateur PostgreSQL (ex: psql -U postgres)
CREATE ROLE tp_api WITH
    LOGIN
    PASSWORD '<mot_de_passe_local_a_definir>'
    NOSUPERUSER
    NOCREATEDB
    NOCREATEROLE
    NOINHERIT;

CREATE DATABASE tp_rest OWNER tp_api ENCODING 'UTF8';
CREATE DATABASE tp_rest_test OWNER tp_api ENCODING 'UTF8';

\connect tp_rest
ALTER SCHEMA public OWNER TO tp_api;
GRANT USAGE, CREATE ON SCHEMA public TO tp_api;

\connect tp_rest_test
ALTER SCHEMA public OWNER TO tp_api;
GRANT USAGE, CREATE ON SCHEMA public TO tp_api;
```

### Persistance des données et profil `tp` (`ddl-auto=update`)

- Hors profil `tp` ([`application.properties`](src/main/resources/application.properties)), `spring.jpa.hibernate.ddl-auto=none` est configuré : aucune modification automatique du schéma n'est autorisée.
- Dans le profil `tp` ([`application-tp.properties`](src/main/resources/application-tp.properties)), `spring.jpa.hibernate.ddl-auto=update` met à jour les tables manquantes au démarrage sans supprimer ni recréer les tables existantes.
- Contrairement à `create` (qui détruit et recrée le schéma à chaque démarrage) ou `create-drop` (qui le supprime aussi à l'arrêt), `update` permet de **conserver les données entre deux démarrages**.
- **Limites** : `update` ne remplace pas des migrations versionnées (Flyway/Liquibase) ; il ne supprime pas les colonnes ou contraintes obsolètes et ne modifie pas systématiquement les contraintes déjà existantes en base.

---

## 3. Configuration des variables d'environnement et clé JWT

Aucun secret, mot de passe ou clé JWT n'est codé en dur dans le dépôt. Un modèle sans secrets est fourni dans [`.env.example`](.env.example), et les fichiers `.env` locaux sont exclus par [`.gitignore`](.gitignore).

> **Important :** Spring Boot ne lit **pas** automatiquement un fichier `.env`. Vous devez exporter les variables dans votre shell avant de démarrer l'application (ou les configurer dans votre IDE).

| Variable | Exemple documentaire (sans secret réel) | Usage |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/tp_rest` | URL JDBC PostgreSQL |
| `DB_USERNAME` | `tp_api` | Identifiant PostgreSQL applicatif |
| `DB_PASSWORD` | `<mot_de_passe_local_a_definir>` | Mot de passe PostgreSQL (obligatoire) |
| `JWT_SECRET_BASE64` | `<cle_base64_generee_localement>` | Clé HMAC-SHA256 encodée en Base64 (`>= 32` octets décodés, obligatoire) |
| `JWT_TTL_SECONDS` | `900` | Durée de validité du jeton en secondes (`900` = 15 min) |
| `SPRING_PROFILES_ACTIVE` | `tp` | Profil d'exécution du TP |

Si une variable obligatoire (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD` ou `JWT_SECRET_BASE64`) est absente, vide ou invalide, l'application **refuse de démarrer**.

### Générer une clé JWT conforme (au moins 32 octets aléatoires)

Une simple phrase ou suite de 32 caractères choisis à la main ne convient pas. Générez 32 octets cryptographiquement aléatoires encodés en Base64 :

- **PowerShell :**
  ```powershell
  $bytes = New-Object byte[] 32
  [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
  [Convert]::ToBase64String($bytes)
  ```
- **Linux / macOS / Git Bash :**
  ```bash
  openssl rand -base64 32
  ```

Vérification de la taille après décodage (doit afficher `32` octets minimum) :
```powershell
[Convert]::FromBase64String("<cle_base64_generee_localement>").Length
```

### Définir les variables localement

**PowerShell :**
```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/tp_rest"
$env:DB_USERNAME = "tp_api"
$env:DB_PASSWORD = "<mot_de_passe_local_a_definir>"
$env:JWT_SECRET_BASE64 = "<cle_base64_generee_localement>"
$env:JWT_TTL_SECONDS = "900"
$env:SPRING_PROFILES_ACTIVE = "tp"
```

**Bash / Linux / macOS (si vous utilisez un fichier `.env` copié depuis `.env.example`) :**
```bash
set -a
source .env
set +a
```

---

## 4. Initialisation du premier `ADMIN` (profil `bootstrap`) et création d'un `USER`

Aucun endpoint public d'initialisation ni mot de passe par défaut n'est présent dans l'application.

### Étape 1 — Créer le premier `ADMIN` avec `bootstrap`

Démarrez **une seule instance** avec le profil `bootstrap` ajouté temporairement à `tp`, et définissez les variables temporaires :

**PowerShell :**
```powershell
$env:SPRING_PROFILES_ACTIVE = "tp,bootstrap"
$env:BOOTSTRAP_ADMIN_NAME = "Administrateur Initial"
$env:BOOTSTRAP_ADMIN_EMAIL = "admin@example.com"
$env:BOOTSTRAP_ADMIN_PASSWORD = "<mot_de_passe_admin_local_a_definir>"

.\mvnw.cmd spring-boot:run
```

Comportement garanti par [`BootstrapAdminRunner`](src/main/java/com/projet/tp_test/config/BootstrapAdminRunner.java) :
- Applique exactement les mêmes validations et le même hachage BCrypt que les autres créations.
- Crée le compte `ADMIN` uniquement si **aucun** `ADMIN` n'existe encore en base.
- Si un `ADMIN` existe déjà, ne modifie aucun compte.
- Si aucun `ADMIN` n'existe mais que l'email choisi est déjà attribué à un `USER`, arrête l'initialisation avec une erreur explicite sans promouvoir le compte existant ni modifier son mot de passe.

### Étape 2 — Désactiver `bootstrap` immédiatement après réussite

1. Arrêtez l'application (`Ctrl+C`).
2. Supprimez les variables temporaires et ne conservez que le profil `tp` :
   ```powershell
   Remove-Item Env:BOOTSTRAP_ADMIN_NAME, Env:BOOTSTRAP_ADMIN_EMAIL, Env:BOOTSTRAP_ADMIN_PASSWORD -ErrorAction SilentlyContinue
   $env:SPRING_PROFILES_ACTIVE = "tp"
   .\mvnw.cmd spring-boot:run
   ```

### Étape 3 — Créer un `USER` de test via l'endpoint public

Appelez `POST /api/auth/register` (ou utilisez Swagger UI) :
```json
{
  "name": "Alice Dupont",
  "email": "alice.dupont@example.com",
  "password": "<mot_de_passe_utilisateur_local>"
}
```
Le serveur attribue automatiquement le rôle `USER` et renvoie `201 Created` avec l'en-tête `Location`.

---

## 5. Architecture, URI et choix de sécurité

### Endpoints HTTP

| Méthode | Chemin | Fonction | Accès | Succès |
| --- | --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Inscrire un compte `USER` | Public | `201` (+ `Location`) |
| `POST` | `/api/auth/login` | Authentifier et émettre un JWT | Public | `200` |
| `GET` | `/api/products` | Lister les produits | `USER` ou `ADMIN` | `200` |
| `GET` | `/api/products/{id}` | Consulter un produit | `USER` ou `ADMIN` | `200` |
| `POST` | `/api/products` | Créer un produit | `ADMIN` | `201` (+ `Location`) |
| `PUT` | `/api/products/{id}` | Modifier un produit | `ADMIN` | `200` |
| `DELETE` | `/api/products/{id}` | Supprimer un produit | `ADMIN` | `204` (sans corps) |
| `GET` | `/api/users` | Lister les utilisateurs | `ADMIN` | `200` |
| `GET` | `/api/users/{id}` | Consulter un utilisateur | `ADMIN` | `200` |
| `POST` | `/api/users` | Créer un utilisateur et son rôle | `ADMIN` | `201` (+ `Location`) |
| `PUT` | `/api/users/{id}` | Modifier un utilisateur | `ADMIN` | `200` |
| `DELETE` | `/api/users/{id}` | Supprimer un utilisateur | `ADMIN` | `204` (sans corps) |

### Choix de sécurité retenus pour le TP

- **Stateless (`SessionCreationPolicy.STATELESS`)** : aucune session serveur, aucun `formLogin`, aucun `httpBasic`.
- **Désactivation de CSRF** : les jetons JWT transitent uniquement via l'en-tête HTTP `Authorization: Bearer <token>`, sans aucun cookie d'authentification ; les attaques CSRF par envoi automatique de cookies ne s'appliquent donc pas.
- **Vérification en base à chaque requête** : [`JwtAuthenticationFilter`](src/main/java/com/projet/tp_test/security/JwtAuthenticationFilter.java) vérifie la signature HS256, l'algorithme et l'expiration, puis recharge le compte en base via le sujet (`id`) pour appliquer son rôle actuel (`ROLE_USER` ou `ROLE_ADMIN`). Un compte supprimé reçoit immédiatement `401` ; un compte rétrogradé reçoit immédiatement `403` sur les routes `ADMIN`.
- **Limites de révocation** : le renouvellement (refresh token) et l'invalidation anticipée après changement de mot de passe restent hors périmètre pour ce TP ; un jeton valide déjà émis reste utilisable jusqu'à son expiration (`JWT_TTL_SECONDS=900`) tant que le compte existe en base.
- **Erreurs centralisées JSON** : format uniforme `{ "status": ..., "message": "...", "errors": { ... } }` pour toutes les erreurs (`400`, `401`, `403`, `404`, `409`), sans fuite de mot de passe, hachage, token ou trace SQL.

---

## 6. Documentation et démonstration avec Swagger UI

Avec le profil `tp` actif, la documentation est accessible sans jeton aux adresses suivantes :
- Swagger UI : `http://localhost:8080/swagger-ui/index.html` (redirection depuis `http://localhost:8080/swagger-ui.html`)
- Spécification OpenAPI JSON : `http://localhost:8080/v3/api-docs`
- Spécification OpenAPI YAML : `http://localhost:8080/v3/api-docs.yaml`

### Parcours de démonstration dans Swagger UI

1. Ouvrez `http://localhost:8080/swagger-ui/index.html` sans jeton et inscrivez un compte via `POST /api/auth/register` (`role` retourné : `USER`).
2. Connectez-vous via `POST /api/auth/login` et copiez la valeur `accessToken`.
3. Cliquez sur **Authorize**, collez **uniquement le JWT** (sans guillemets ni préfixe `Bearer`), validez puis fermez la fenêtre.
4. Appelez `GET /api/products` (`200`), puis tentez `POST /api/products` et `GET /api/users` (`403`).
5. Cliquez sur **Authorize** -> **Logout**, connectez-vous avec le compte `ADMIN`, collez son `accessToken`, puis testez le CRUD complet des produits et des utilisateurs (`201`, `200`, `204`).
6. Cliquez sur **Logout** et appelez `GET /api/products` (`401`). Avec un compte autorisé, démontrez une erreur de validation (`400`) et un conflit d'email (`409`).

---

## 7. Exécuter les tests

Les tests unitaires et de sécurité WebMvc s'exécutent sans base externe, et la suite d'intégration PostgreSQL [`PostgresIntegrationTest`](src/test/java/com/projet/tp_test/PostgresIntegrationTest.java) utilise la base dédiée `tp_rest_test`.

### Suite complète (incluant PostgreSQL sur `tp_rest_test`)

```powershell
$env:TEST_DB_URL = "jdbc:postgresql://localhost:5432/tp_rest_test"
$env:TEST_DB_USERNAME = "tp_api"
$env:TEST_DB_PASSWORD = "<mot_de_passe_local_a_definir>"
.\mvnw.cmd test
```

### Tests unitaires et sécurité WebMvc uniquement (sans connexion PostgreSQL)

```powershell
.\mvnw.cmd "-Dtest=ValidationServiceTest,JwtServiceTest,BootstrapAdminRunnerTest,ApiSecurityWebMvcTest" test
```
