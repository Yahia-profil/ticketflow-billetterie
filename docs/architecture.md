# Architecture de TicketFlow

## Vue globale

Le navigateur communique avec le serveur de session web. Celui-ci vérifie les rôles et transmet les appels métier via Spring Cloud Gateway. Les services publient les événements de réservation, paiement et contrôle dans Kafka, où les consommateurs les traitent indépendamment.

```mermaid
flowchart LR
    Browser["Navigateur Angular"] --> Nginx["Nginx"]
    Nginx --> Session["Serveur de session Node.js"]
    Session --> Accounts[("SQLite · comptes web")]
    Session --> Gateway["Spring Cloud Gateway"]
    Gateway --> Catalogue["Catalogue · clients"]
    Gateway --> Booking["Réservation"]
    Gateway --> Operations["Billets · contrôle · facturation · reporting · promotions"]
    Gateway --> Assistant["Assistant · Spring AI"]
    Assistant --> Catalogue
    Assistant --> Ollama["Ollama · mode local optionnel"]
    Booking --> Catalogue
    Booking --> Pricing["Tarification"]
    Booking --> Payment["Paiement simulé"]
    Catalogue --> Kafka["Apache Kafka"]
    Booking --> Kafka
    Payment --> Kafka
    Pricing --> Kafka
    Kafka --> Consumers["Billets · notifications · file d'attente · facturation · reporting · audit"]
    Consumers --> Kafka
    Gateway -. découverte .-> Eureka["Eureka"]
    Gateway -. configuration .-> Config["Spring Cloud Config"]
    Booking -. découverte .-> Eureka
    Booking -. configuration .-> Config
```

Chaque service métier qui persiste des données dispose de sa propre base H2. Docker Compose assemble les composants de la démo. L’assistant fonctionne par défaut sans modèle et peut utiliser Spring AI avec Ollama pour les questions sur le catalogue public.

## Diagramme de classes métier

Les associations ci-dessous correspondent aux identifiants échangés entre les services. Les entités appartiennent à des bases distinctes et les liens ne sont pas des relations JPA entre services.

```mermaid
classDiagram
    class Event {
        +Long id
        +String title
        +Instant startsAt
        +int totalCapacity
        +int reservedCapacity
        +BigDecimal ticketPrice
    }
    class Booking {
        +Long id
        +Long eventId
        +Long customerId
        +int quantity
        +BigDecimal totalAmount
        +BookingStatus status
        +Instant expiresAt
    }
    class Payment {
        +Long id
        +Long bookingId
        +Long customerId
        +BigDecimal amount
        +Outcome status
    }
    class Ticket {
        +Long bookingId
        +Long eventId
        +String code
        +Instant issuedAt
    }
    class CheckIn {
        +String ticketCode
        +Long bookingId
        +Long eventId
        +Instant checkedInAt
    }
    class Invoice {
        +Long paymentId
        +Long bookingId
        +String number
        +BigDecimal amount
        +Instant issuedAt
    }
    class WaitlistEntry {
        +Long eventId
        +Long customerId
        +WaitlistStatus status
    }
    Event "1" --> "0..*" Booking : eventId
    Event "1" --> "0..*" WaitlistEntry : eventId
    Booking "1" --> "0..*" Payment : bookingId
    Booking "1" --> "0..1" Ticket : bookingId
    Booking "1" --> "0..*" Invoice : bookingId
    Payment "1" --> "0..1" Invoice : paymentId
    Ticket "1" --> "0..1" CheckIn : ticketCode
```
