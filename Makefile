.PHONY: help install dev build test infra-up infra-down infra-logs infra-reset clean

help:
	@echo "Credit Approval Monorepo - Available Commands"
	@echo ""
	@echo "Setup:"
	@echo "  make install          Install all dependencies (npm + mvn)"
	@echo ""
	@echo "Development:"
	@echo "  make dev              Start everything (infra + API + frontend) - WARNING: blocks terminal"
	@echo "  make dev-api          Start API only (requires infra running)"
	@echo "  make dev-web          Start frontend only"
	@echo ""
	@echo "Build & Test:"
	@echo "  make build            Build API and web (production)"
	@echo "  make test             Run API tests"
	@echo ""
	@echo "Infrastructure (Docker):"
	@echo "  make infra-up         Start Temporal + PostgreSQL"
	@echo "  make infra-down       Stop all containers"
	@echo "  make infra-logs       View container logs"
	@echo "  make infra-reset      Reset infrastructure (deletes data)"
	@echo ""
	@echo "Database:"
	@echo "  make db-shell         Connect to PostgreSQL shell"
	@echo "  make db-reset         Reset database tables"
	@echo ""
	@echo "Clean:"
	@echo "  make clean            Remove build artifacts and node_modules"

install:
	npm install
	cd apps/web && npm install
	cd apps/api && mvn clean install -DskipTests

dev: infra-up dev-api dev-web

dev-api:
	cd apps/api && mvn spring-boot:run

dev-web:
	cd apps/web && npm run dev

build: build-api build-web

build-api:
	cd apps/api && mvn clean install -DskipTests

build-web:
	cd apps/web && npm install && npm run build

test:
	cd apps/api && mvn test

infra-up:
	docker-compose up -d
	@echo "✅ Infrastructure started"
	@echo "Temporal UI: http://localhost:8088"
	@echo "PostgreSQL: localhost:5432"

infra-down:
	docker-compose down
	@echo "✅ Infrastructure stopped"

infra-logs:
	docker-compose logs -f

infra-reset:
	docker-compose down -v
	docker-compose up -d
	@echo "✅ Infrastructure reset (data cleared)"

db-shell:
	docker exec -it temporal2-postgres-1 psql -U temporal -d temporal

db-reset:
	docker exec -it temporal2-postgres-1 psql -U temporal -d temporal -c "TRUNCATE credit_applications CASCADE;"
	@echo "✅ Database reset"

clean:
	rm -rf apps/api/target
	rm -rf apps/web/dist
	rm -rf apps/web/node_modules
	rm -rf node_modules
	@echo "✅ Cleanup complete"
