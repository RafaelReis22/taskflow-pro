COMPOSE ?= docker compose
API_DIR := taskflow-api
WEB_DIR := taskflow-web

.PHONY: help dev test seed infra-up infra-down infra-reset api-run api-test api-verify web-install web-dev web-check web-build quality logs ps

help:
	@echo "TaskFlow Pro"
	@echo ""
	@echo "Comandos principais:"
	@echo "  make dev           Inicia infraestrutura, API e web em modo local"
	@echo "  make test          Executa smoke checks de backend e frontend"
	@echo "  make seed          Semeia dados de exemplo para demo"
	@echo "  make infra-up      Sobe Postgres, Redis, RabbitMQ, OPA e MailHog"
	@echo "  make api-run       Roda o backend Spring Boot"
	@echo "  make web-dev       Roda o frontend Next.js"
	@echo "  make quality       Roda validações rápidas de API e web"
	@echo "  make infra-reset   Apaga volumes locais e recria a infra de dev"

dev:
	./scripts/dev.sh

test:
	@echo "Running backend and frontend smoke checks..."
	$(MAKE) api-test
	$(MAKE) web-check
	$(MAKE) web-build

seed:
	./scripts/seed.sh

infra-up:
	$(COMPOSE) up -d postgres redis rabbitmq opa mailhog

infra-down:
	$(COMPOSE) down

infra-reset:
	$(COMPOSE) down -v
	$(COMPOSE) up -d postgres redis rabbitmq opa mailhog

api-run:
        cd $(API_DIR) && ../scripts/run-maven.sh spring-boot:run

api-test:
	cd $(API_DIR) && ../scripts/run-maven.sh test -DskipITs

api-verify:
	cd $(API_DIR) && ../scripts/run-maven.sh verify -Dspring.profiles.active=test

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
