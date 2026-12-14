# Webhook Delivery Service

A service that accepts events and delivers them to registered subscribers as signed
HTTP webhooks, with retries and a dead-letter queue.

**Stack:** Java 17, Spring Boot 3, RabbitMQ, MongoDB, Maven, Docker Compose.

## Planned scope (v1)

- `POST /subscriptions`: register a subscriber (URL, secret, event types)
- `POST /events`: receive an event (with an idempotency key)
- RabbitMQ queue + worker that delivers events via HTTP POST with an HMAC-SHA256 signature header
- Retries with growing delay (1 min, 5 min, 30 min), then a dead-letter queue
- `GET /deliveries`: delivery log with status; `POST /deliveries/{id}/retry`: manual redelivery
- MongoDB stores subscribers and the delivery log

Status: `POST /subscriptions` implemented. The rest of v1 is in progress.

## Running locally

Prerequisites: JDK 17+, Maven 3.9+, Docker.

```bash
# Start MongoDB and RabbitMQ
docker compose up -d

# Run the tests
mvn test

# Run the app (http://localhost:8080)
mvn spring-boot:run
```

RabbitMQ management UI: http://localhost:15672 (user `webhook`, password `webhook`).

## Configuration

Defaults in `src/main/resources/application.yml` match `docker-compose.yml`.
Override with environment variables:

| Variable            | Default                                                          |
|---------------------|------------------------------------------------------------------|
| `MONGODB_URI`       | `mongodb://webhook:webhook@localhost:27017/webhooks?authSource=admin` |
| `RABBITMQ_HOST`     | `localhost`                                                      |
| `RABBITMQ_PORT`     | `5672`                                                           |
| `RABBITMQ_USERNAME` | `webhook`                                                        |
| `RABBITMQ_PASSWORD` | `webhook`                                                        |
| `SERVER_PORT`       | `8080`                                                           |

The credentials are for local development only.
