# Démo locale de bout en bout

Depuis la racine du projet, démarre Docker Desktop puis exécute :

```powershell
./infra/start-demo.ps1
```

Ouvre [TicketFlow](http://127.0.0.1:4200/). Pour le parcours client, crée un compte ou utilise `client@ticketflow.test` avec la valeur de `DEMO_CLIENT_PASSWORD` dans `infra/.env.ticketflow-demo`. Pour le contrôle et les rapports, utilise `admin@ticketflow.test` avec `DEMO_ADMIN_PASSWORD`. Les mots de passe sont générés au premier démarrage.

L’espace **Profil** permet au client d’enregistrer son nom et son téléphone. L’admin peut créer un brouillon dans **Événements**, modifier ses informations, le publier puis le clôturer. Vérifie depuis le catalogue public que seul l’événement publié y apparaît.

Le code `DEMO10` applique une remise de 10 %. Dans **Promotions**, l’admin peut créer un code avec une remise, des dates de validité et un nombre maximal d’utilisations.

Après le démarrage, lance la vérification automatisée avec Node.js 24. Elle crée deux comptes et un événement de test dans la démo locale, vérifie les droits d’accès et exerce les parcours d’achat, puis clôture l’événement.

```powershell
node infra/smoke-demo.mjs
```

## Paiement approuvé

1. Dans le catalogue, ouvre un événement et relève le total avant de confirmer le paiement simulé.
2. Ouvre **Mes billets** et télécharge le QR. Dans **Mes factures**, recherche le numéro de réservation. Actualise si Kafka traite encore le paiement. Une facture du montant payé apparaît.
3. Connecte-toi comme admin, importe l'image dans **Contrôle** et valide l'entrée. Une deuxième validation du même QR est refusée.
4. Dans **Reporting**, calcule les ventes pour la date du paiement en UTC, puis le remplissage de l'événement. Vérifie les différences avant/après pour isoler cette réservation des données déjà présentes.

## Refus de paiement

Crée une réservation distincte et choisis **Refusé** dans le simulateur. Son statut devient **Paiement refusé**. La recherche par numéro de réservation ne renvoie aucune facture et le montant n'augmente pas les revenus du rapport.

Pour vérifier une indisponibilité temporaire, sélectionne **Indisponible**, puis reviens dans **Mes billets**. La réservation reste en attente. Sélectionne **Reprendre le paiement** et confirme le paiement avant l’expiration.

## Service de facturation arrêté

```powershell
docker compose --env-file infra/.env.ticketflow-demo -f infra/docker-compose.yml -f infra/web-compose.yml --profile full --profile admission stop invoice-service
# Réserve, paie et récupère le billet dans le navigateur.
docker compose --env-file infra/.env.ticketflow-demo -f infra/docker-compose.yml -f infra/web-compose.yml --profile full --profile admission start invoice-service
```

L'achat reste disponible. Après redémarrage, la session client retrouve la facture créée à partir du paiement en attente dans Kafka.

## Rejeu

Les tests envoient deux fois les mêmes enveloppes Kafka aux consommateurs et interrogent les API sur leurs bases réelles de test.

```powershell
./mvnw.cmd -B -ntp -pl services/invoice-service,services/reporting-service -am verify
```

Le rejeu laisse une seule facture par paiement. Les nombres de réservations, de billets et d'entrées, les revenus et les places vendues restent identiques. Le test reporting vérifie aussi qu'une annulation retire les places du remplissage.

### Assistant avec Spring AI

La démo démarre en mode `stub`. Pour activer les réponses générées localement, démarre Ollama,
télécharge le modèle `qwen2.5:1.5b`, puis configure les variables avant de lancer le script de démo.

```powershell
ollama pull qwen2.5:1.5b
$env:ASSISTANT_LLM_PROVIDER = 'ollama'
$env:OLLAMA_BASE_URL = 'http://host.docker.internal:11434'
$env:OLLAMA_MODEL = 'qwen2.5:1.5b'
powershell -ExecutionPolicy Bypass -File infra/start-demo.ps1
```

Cette adresse suppose que les conteneurs Docker Desktop peuvent joindre Ollama sur le port 11434
de la machine hôte. Si Ollama écoute uniquement sur la boucle locale et n'est pas joignable depuis Docker,
configure son écoute sur une interface accessible au réseau Docker en limitant l'accès à la machine.
Le modèle aide à répondre aux questions sur le catalogue public. Le statut d'une réservation reste
vérifié par le serveur de session dans le compte du client. En cas d'indisponibilité du modèle, les
réponses déterministes de la démo restent disponibles.
