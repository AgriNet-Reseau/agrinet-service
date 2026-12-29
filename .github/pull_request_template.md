## Objet

<!-- Ce que fait cette PR, en une ou deux phrases. -->

- **Cellule / binôme** : <!-- ex. cellule-01 (A) -->
- **UC concerné(s)** : <!-- ex. SUV-03, CNX-06, ou "transverse" -->
- **Issue / tâche liée** : <!-- #12, ou lien -->

## Changements

-
-

## Comment tester

<!-- Commandes, URL, données à créer... -->

```bash

```

## Vérifications

- [ ] La branche cible est la bonne (`develop`)
- [ ] La CI est verte (`test`)
- [ ] Aucun secret, `.env` ou clé API dans le diff
- [ ] Fichiers générés par Yowyob (`.yowyob/lock.yaml`) non déplacés, non renommés
- [ ] Pas d'appel direct à un client Kernel depuis un contrôleur (passer par un service applicatif)
- [ ] `Idempotency-Key` présente sur toute écriture Payment / Sales / Notification
- [ ] Contrat d'API (OpenAPI) mis à jour si un endpoint change, et binômes concernés prévenus
- [ ] Migration Liquibase ajoutée si le schéma change (jamais modifier un changeSet déjà fusionné)
- [ ] Tests ajoutés ou mis à jour pour les services et contrôleurs touchés

## Revue croisée

<!-- Un membre d'un AUTRE binôme doit approuver. Le mentionner ici. -->
Relecteur demandé :
