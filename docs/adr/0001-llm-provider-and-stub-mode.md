# ADR 0001 : Fournisseur IA et mode stub par défaut

- **Statut** : Accepté pour le mode local
- **Contexte** : `ai-assistant-service` doit fournir des réponses informatives en lecture seule sans bloquer le parcours de réservation si l'IA ou le réseau est indisponible.
- **Décision** : Isoler l'accès au modèle derrière `LlmClient`. La démo utilise `StubLlmClient` par défaut. Le mode `ollama` utilise le `ChatClient` de Spring AI et un modèle hébergé localement.
- **Conséquences** : Le service démarre et se teste hors ligne sans clé secrète dans Git ; une panne du fournisseur retourne une réponse d'indisponibilité sans impact sur les réservations.
