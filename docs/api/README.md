# Contrats d'API d'AgriNet

Un fichier OpenAPI 3.1 par cellule et par domaine décrit ce qu'`agrinet-service` expose au
frontend (via le BFF Next.js). Le contrat est écrit **avant** le code, relu en PR par les binômes
qui le consomment, puis gelé au jalon J3. Après J3, toute modification passe par une PR relue par
les mêmes binômes.

Modèle à copier : [`c03-parcelle.yaml`](c03-parcelle.yaml).

## Nommage des fichiers

`c0X-<domaine>.yaml` : `c02-identity.yaml`, `c03-parcelle.yaml`, `c04-marketplace.yaml`,
`c05-notification.yaml`…

## Conventions communes

| Sujet | Règle |
|---|---|
| Chemins | `/api/<ressource-au-pluriel>`, en minuscules, mots séparés par `-` |
| Identifiants | UUID. Un objet qui renvoie à un objet du noyau garde **l'identifiant Yowyob** (`actorId`, `organizationId`, `productId`), sans en créer un autre |
| Champs JSON | `camelCase`. Dates en ISO 8601 UTC (`2026-12-29T10:00:00Z`) |
| Géographie | WGS84 (EPSG:4326), GeoJSON, ordre `[longitude, latitude]` |
| Montants | entier en plus petite unité (`amount: 15000`) + `currency: "XAF"`. Jamais de nombre décimal |
| Listes | paramètres `page` (à partir de 0) et `size` (20 par défaut, 100 au plus) ; réponse `{ items, page, size, totalElements }` |
| Création | `POST` → `201` + l'objet créé + en-tête `Location` |
| Modification partielle | `PATCH` : seuls les champs présents sont modifiés |
| Suppression | `DELETE` → `204`. Pour un objet métier, préférer un statut `ARCHIVED` à un effacement |
| Erreurs | format de `ApiExceptionHandler` (voir ci-dessous) |
| Écriture sensible | en-tête `Idempotency-Key` (UUID) sur les créations de paiement, commande et notification |

### Organisation (coopérative)

Le noyau Yowyob **n'utilise pas d'en-tête `X-Organization-Id`** pour agir au nom d'une
organisation : il passe `organizationId` dans le chemin (`/api/organizations/{organizationId}/…`)
ou en paramètre de requête. AgriNet fait de même :

- ressource personnelle : `/api/parcelles`
- ressource d'une coopérative : `/api/organizations/{organizationId}/parcelles`

Le backend vérifie toujours que l'utilisateur est membre de l'organisation : un `organizationId`
reçu ne prouve rien.

### Authentification

Le navigateur ne parle qu'au BFF. Le BFF relaie à `agrinet-service` le jeton OneID de la session
(`Authorization: Bearer …`). AgriNet n'émet **aucun** jeton et n'expose aucune route de connexion.
Les contrats déclarent donc seulement le schéma `oneIdBearer`. Le détail (validation du jeton,
transmission par le BFF) sera fixé par les binômes A et B.

### Format d'erreur

C'est celui que produit `ApiExceptionHandler`. Ce n'est pas RFC 9457 ; l'écart est connu et
volontaire.

```json
{
  "success": false,
  "status": 400,
  "error": "Bad Request",
  "message": "La requête est invalide.",
  "details": { "nom": "must not be blank" },
  "timestamp": "2026-12-29T10:00:00Z"
}
```

`details` n'apparaît que pour les erreurs de validation.

## Vérifier un contrat

```bash
npx @redocly/cli lint docs/api/c03-parcelle.yaml
```

Une fois le code écrit, comparez avec ce que Spring génère réellement :
`http://localhost:8080/v3/api-docs`.
