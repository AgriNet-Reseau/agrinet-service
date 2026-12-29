# Kernel spécialisé — agrinet-service

Ce projet est une **façade Kernel** : il possède son déploiement et ses règles métier, mais délègue
les capacités sélectionnées au Kernel Yowyob par API. Il ne copie ni la base de données ni le code
interne des cores distants.

## Cores consommés

- **Auth** (RT-comops-auth-core) — `/api/auth`, 54 endpoints : Inscription, connexion, MFA, vérification d'email, jetons, sessions, changement d'organisation et OpenID Connect.
- **Roles** (RT-comops-roles-core) — `/api/roles`, 10 endpoints : Rôles et permissions des membres d'une organisation.
- **Actor** (RT-comops-actor-core) — `/api/actors`, 13 endpoints : Acteurs métier : profils, onboarding et relations.
- **Administration** (RT-comops-administration-core) — `/api/administration`, 46 endpoints : Administration de la plateforme : catalogue des permissions, rôles par défaut, revue des profils.
- **Adresses & contacts** (RT-comops-common-core) — `/api`, 6 endpoints : Adresses et contacts partagés par tous les modules.
- **File** (RT-comops-file-core) — `/api/files`, 19 endpoints : Fichiers, stockage, gouvernance documentaire et hub de documents.
- **KYC (VerifID)** (RT-comops-verifid-core) — `/api/kyc`, 1 endpoints : Vérification de pièces d'identité (OCR + IA) via VerifID.
- **Organization** (RT-comops-organization-core) — `/api/organizations`, 93 endpoints : Organisations, agences, membres, invitations, points d'intérêt et domaines d'activité.
- **Settings** (RT-comops-settings-core) — `/api/settings`, 25 endpoints : Paramètres métier, options générales et séquences de documents.
- **Resource** (RT-comops-resource-core) — `/api/resources`, 48 endpoints : Ressources matérielles : cycle de vie, réservations, affectations et espaces physiques.
- **Product** (RT-comops-product-core) — `/api/product-core`, 152 endpoints : Catalogue produits : articles, variantes, catégories, fabrication et services.
- **Inventory** (RT-comops-inventory-core) — `/api/inventory`, 28 endpoints : Inventaires : sessions de comptage, entrepôts et régularisations.
- **Stock matières (arrière-boutique)** (RT-comops-material-stock-core) — `/api/material-stock`, 22 endpoints : Stock des matières premières et conversions en produits finis.
- **Stock (avant-boutique)** (RT-comops-stock-core) — `/api/stock`, 19 endpoints : Stock des produits finis : soldes valorisés, réceptions, ventes, transferts et transformations.
- **Tiers (Commercial)** (RT-comops-tp-core) — `/api/third-parties`, 158 endpoints : Tiers : clients, fournisseurs, prospects et agents commerciaux.
- **Sales** (RT-comops-sales-core) — `/api/sales`, 8 endpoints : Commandes de vente : création, confirmation, annulation et retours.
- **Factures & points de vente** (RT-comops-billing-sales-core) — `/api/factures`, 57 endpoints : Factures clients et fournisseurs, vendeurs, points de vente et sessions de caisse POS.
- **Billing** (RT-comops-billing-core) — `/api`, 72 endpoints : Documents commerciaux : bons de commande, d'achat et de livraison, proformas et paiements.
- **Payment** (RT-comops-payment-core) — `/api/payments`, 121 endpoints : Paiements et wallets : encaissement (MyCoolPay, Stripe), recharges, séquestre et offres.
- **Plan** (RT-comops-plan-core) — `/api/plans`, 9 endpoints : Plans d'abonnement : consultation, achat et souscriptions.
- **Delivery** (RT-comops-delivery-core) — `/api/deliveries`, 19 endpoints : Livraisons : offres aux livreurs, suivi, remise contre preuve et lien de paiement.
- **Education** (RT-comops-education-core) — `/api/v1/education`, 94 endpoints : Cours, unités, blogs, podcasts et candidatures d'éditeurs.
- **Forum** (RT-comops-forum-core) — `/api/v1/forum`, 35 endpoints : Espaces communautaires, sujets et messages.
- **Newsletter** (RT-comops-newsletter-core) — `/api/v1/newsletter`, 68 endpoints : Publications éditoriales, rédaction, modération et abonnements lecteurs.
- **Dispute** (RT-comops-dispute-core) — `/api/disputes`, 18 endpoints : Litiges : ouverture, échanges, arbitrage et résolution.
- **Ratings** (RT-comops-ratings-core) — `/api/v1/ratings`, 18 endpoints : Notes, commentaires et réponses.
- **Notification** (RT-comops-notification-core) — `/api/notifications`, 15 endpoints : Email, SMS, WhatsApp, push et temps réel : modèles, rappels, envois et boîte de réception.
- **Plateforme (Kernel)** (RT-comops-kernel-core) — `/api`, 56 endpoints : Applications clientes, catalogue des services, ForwardAuth passerelle, observabilité et audits.
- **LOCATION_MAPS** — Location & Maps, application de l'écosystème (`LOCATION_MAPS_BASE_URL`) : Plateforme carte mutualisee MAAS-Yowyob : itineraires, geocodage, geofences, analyse spatiale, terrain, tuiles (map.yowyob.com). Acces par cle d'application (X-Client-Id + X-Api-Key) via la passerelle.

## Frontière d'indépendance

- Les secrets ClientApplication restent côté serveur.
- Les appels sortants sont bornés dans le temps et traduits en erreurs métier.
- Cette façade peut ajouter ses propres domaines et sa propre base.
- Une indépendance totale exige une distribution physique des modules et de leurs migrations ;
  elle ne doit pas être simulée par une copie non vérifiée des dossiers du monolithe.

## Mise en service

1. Créer la ClientApplication avec les services ci-dessus.
2. Configurer KERNEL_BASE_URL, KERNEL_CLIENT_ID et KERNEL_API_KEY.
3. Déployer cette application sous son propre domaine/path.
4. Exécuter `yowyob doctor .` puis les tests Maven avant publication.
