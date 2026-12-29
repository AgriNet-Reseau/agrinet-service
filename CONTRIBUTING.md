# Contribuer à agrinet-service

`agrinet-service` est **le seul backend d'AgriNet**. Le dossier `Agrinet_backend/` du dépôt
`AgriNet` est gelé : n'y ajoutez plus de code.

Ce dépôt a été généré par Yowyob Initializr et sera déployé par Yowyob. Une seule erreur sur la
structure générée peut bloquer ce déploiement : lisez la section « Fichiers intouchables » avant
votre première PR.

## 1. Démarrer en local

Prérequis : Java 21, Maven 3.9+, Docker.

```bash
git clone git@github.com:AgriNet-Reseau/agrinet-service.git
cd agrinet-service
cp .env.example .env
```

Dans `.env`, changez au minimum :

| Variable | Valeur locale | Pourquoi |
|---|---|---|
| `DB_HOST` | `localhost` | `database` n'existe que dans le réseau de production |
| `DB_PASSWORD` | `dev-password` | doit correspondre au PostgreSQL lancé par `docker-compose.yml` |
| `KERNEL_CLIENT_ID`, `KERNEL_API_KEY` | à demander au binôme A, **en privé** | jamais dans un message de groupe, une issue ou une PR |

**Si le port 5432 est déjà pris** (PostgreSQL installé sur votre machine), ne modifiez pas
`docker-compose.yml`. Créez à la place un `docker-compose.override.yml` local :

```yaml
services:
  postgres:
    ports: !override
      - "127.0.0.1:${DB_PORT:-5432}:5432"
```

puis mettez `DB_PORT=5434` dans `.env`, et excluez le fichier de Git sans toucher au
`.gitignore` : `echo docker-compose.override.yml >> .git/info/exclude`.

Lancer :

```bash
docker compose up -d postgres          # la base seule
mvn test                               # doit afficher BUILD SUCCESS
set -a; . ./.env; set +a               # Spring ne lit pas .env tout seul
mvn spring-boot:run
curl http://localhost:8080/actuator/health   # {"status":"UP"}
```

Swagger UI : http://localhost:8080/swagger-ui.html. Pour arrêter la base :
`docker compose down` (les données sont perdues, c'est voulu en local).

## 2. Branches et pull requests

- `develop` et `main` sont protégées : aucun push direct.
- Tirez vos branches de `develop` : `feature/cellule-0X-<sujet>`, `fix/cellule-0X-<sujet>`,
  `docs/...`, `chore/...`. Exemple : `feature/cellule-03-parcelle`.
- Une PR vers `develop` doit avoir **1 approbation** et la CI **`test`** verte. Si elle touche un
  fichier sensible (voir `.github/CODEOWNERS`), l'approbation doit venir du binôme A.
- Une PR = un sujet. Remplissez le modèle de PR.
- **Le contrat d'API d'un domaine est fusionné avant son code** : voir [`docs/api/`](docs/api/README.md).
- Messages de commit : `feat(cellule-03): ...`, `fix(cellule-04): ...`, `docs(cellule-01): ...`.

## 3. Où ranger son code

L'architecture hexagonale générée est conservée. **On ne crée pas de nouvelles couches : on ajoute
un sous-package par domaine dans chaque couche existante.**

```
com.yowyob.agrinet
├── domain/model/<domaine>/            entités métier, sans Spring ni R2DBC
├── application/port/in/<domaine>/     cas d'usage (interfaces) et commandes
├── application/port/out/<domaine>/    ce dont le domaine a besoin (base, Kernel, notification…)
├── application/service/<domaine>/     implémentation des cas d'usage
├── adapter/in/web/<domaine>/          contrôleurs REST
├── adapter/out/persistence/<domaine>/ entités R2DBC, repositories, adaptateurs
└── adapter/out/kernel/<domaine>/      adaptateurs qui appellent les clients Kernel générés
```

Domaines prévus (un nom court, en minuscules, sans accent) :

| Binôme | Cellule | Domaines |
|---|---|---|
| A | 01 | `platform`, `search` |
| B | 02 | `identity`, `organization` |
| C | 03 | `parcelle`, `campaign`, `stock` |
| D | 04 | `marketplace`, `payment` |
| E | 05 | `content`, `forum`, `trust`, `training`, `notification` |

**Exemple de référence : `SampleItem`**. Il montre le chemin complet
(contrôleur → cas d'usage → service → port → adaptateur → base) avec ses tests. Copiez son
découpage. Il reste dans le dépôt jusqu'à J7 : ne le supprimez pas.

## 4. Base de données (Liquibase)

Pour éviter que cinq binômes modifient tous le même fichier, **une migration = un fichier, préfixé
par la cellule** :

```
src/main/resources/db/changelog/
├── db.changelog-master.yaml       ← on y ajoute seulement une ligne include
├── c03-001-parcelle.yaml
├── c03-002-campagne.yaml
└── c05-001-notification.yaml
```

Dans `db.changelog-master.yaml`, ajoutez **à la fin** :

```yaml
  - include:
      file: db/changelog/c03-001-parcelle.yaml
```

Règles :
- ne modifiez **jamais** un changeset déjà fusionné dans `develop` : écrivez-en un nouveau ;
- `id` du changeset = nom du fichier (`c03-001-parcelle`), `author` = votre identifiant GitHub ;
- toute table métier a une colonne `tenant_id uuid not null`, et vos requêtes filtrent dessus.

## 5. Piège R2DBC : l'identifiant créé par le code

Si votre entité reçoit son identifiant dans le code (`UUID.randomUUID()`), **n'utilisez pas
`repository.save()` pour la créer**. Spring Data voit un `@Id` déjà rempli, fait un `UPDATE`, ne
touche aucune ligne et ne signale aucune erreur : l'API répond 201, mais rien n'est écrit.

Faites un insert explicite, comme `SampleItemRepositoryAdapter` :

```java
return template.insert(toEntity(item)).map(this::toDomain);   // R2dbcEntityTemplate
```

ou un `INSERT` SQL via `DatabaseClient`. Gardez `save()` pour les mises à jour.

**Testez la persistance contre une vraie base** : copiez `SampleItemRepositoryAdapterTest`
(Testcontainers). C'est ce test qui a révélé ce défaut ; un test avec un mock ne l'aurait pas vu.

## 6. Appeler le noyau Yowyob

- Utilisez **uniquement** les clients générés de `adapter/out/kernel/` (`ProductKernelClient`,
  `PaymentKernelClient`…). Ne créez pas votre propre `WebClient` vers `kernel-core.yowyob.com`.
- Ne modifiez pas ces clients. Le domaine déclare un port dans `application/port/out/<domaine>/`,
  et un adaptateur dans `adapter/out/kernel/<domaine>/` l'implémente en appelant le client généré.
- Les chemins disponibles sont dans `API_USAGE.md` et dans l'OpenAPI publique :
  https://kernel-core.yowyob.com/swagger-ui/index.html.
- Les en-têtes `X-Client-Id`, `X-Api-Key` et `X-Tenant-Id` sont ajoutés automatiquement. Ne les
  passez pas à la main et ne les recevez jamais du navigateur.
- **État actuel : le noyau répond 401** tant que Yowyob n'a pas validé l'application. Codez contre
  votre port et testez avec un faux adaptateur ; le branchement réel se fera après validation.
- Binôme D : chaque appel sortant vers `PaymentKernelClient` et `SalesKernelClient` devra porter
  un en-tête `Idempotency-Key`.

## 7. Règles Yowyob à respecter

- Pas de comptes locaux ni de mots de passe : l'identité passe par OneID.
- Pas d'écran de sécurité du compte (mot de passe, 2FA…) : renvoyer vers
  https://auth.yowyob.com/compte.
- Elasticsearch et MinIO sont désactivés volontairement dans `.yowyob/infrastructure.yaml` :
  la recherche passe par le service mutualisé, les fichiers par le core `File`. N'ajoutez pas
  d'instance locale.
- Les erreurs suivent le format de `ApiExceptionHandler` (format maison, pas RFC 9457 ; l'écart
  est connu et sera documenté). Ne le modifiez pas sans l'accord du binôme A.

## 8. Fichiers intouchables

Les fichiers listés dans `.yowyob/lock.yaml` (`generatedFiles`) servent au déploiement Yowyob.
**Ne les déplacez pas, ne les renommez pas et ne les supprimez pas.** Cela comprend notamment :
`pom.xml`, `Dockerfile`, `docker-compose*.yml`, `.env.example`, `.github/workflows/`, `.yowyob/`,
`scripts/` et tous les clients de `adapter/out/kernel/`.

Si une modification de l'un d'eux semble nécessaire (une dépendance dans `pom.xml`, par exemple),
ouvrez une PR à part et demandez la revue du binôme A.

## 9. Secrets

- Ne commitez jamais `.env` (il est dans `.gitignore`) ni une clé Kernel, même dans un test.
- Ne loggez jamais `KERNEL_API_KEY`.
- Une clé publiée par erreur doit être signalée tout de suite au binôme A pour être renouvelée :
  la supprimer dans un commit suivant ne suffit pas.
