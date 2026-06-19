COMPOSE ?= docker compose
API_DIR := taskflow-api
WEB_DIR := taskflow-web

.PHONY: help dev infra-up infra-down infra-reset api-run api-test api-verify web-install web-dev web-check web-build quality logs ps

help:
	@echo "TaskFlow Pro"
	@echo ""
	@echo "Comandos principais:"
	@echo "  make infra-up      Sobe Postgres, Redis, RabbitMQ, OPA e MailHog"
	@echo "  make api-run       Roda o backend Spring Boot"
	@echo "  make web-dev       Roda o frontend Next.js"
	@echo "  make quality       Roda validações rápidas de API e web"
	@echo "  make infra-reset   Apaga volumes locais e recria a infra de dev"

infra-up:
	$(COMPOSE) up -d postgres redis rabbitmq opa mailhog

infra-down:
	$(COMPOSE) down

infra-reset:
	$(COMPOSE) down -v
	$(COMPOSE) up -d postgres redis rabbitmq opa mailhog

api-run:
	cd $(API_DIR) && ./mvnw spring-boot:run

api-test:
	cd $(API_DIR) && ./mvnw test -DskipITs

api-verify:
	cd $(API_DIR) && ./mvnw verify -Dspring.profiles.active=test

web-install:
	cd $(WEB_DIR) && npm ci

web-dev:
	cd $(WEB_DIR) && npm run dev

web-check:
	cd $(WEB_DIR) && npm run type-check

web-build:
	cd $(WEB_DIR) && npm run build

quality: api-test web-build web-check

logs:
	$(COMPOSE) logs -f --tail=200

ps:
	$(COMPOSE) ps
