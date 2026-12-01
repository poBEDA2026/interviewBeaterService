.PHONY: help build up down restart start logs ps clean test build-local up-audit logs-audit test-audit

# Default target
help:
	@echo "InterviewBeaterService - Docker Commands"
	@echo ""
	@echo "Available targets:"
	@echo "  make build          - Build Docker images"
	@echo "  make up             - Start all services"
	@echo "  make down           - Stop all services"
	@echo "  make restart        - Restart all services"
	@echo "  make start          - Build and start all services"
	@echo "  make logs           - Show logs from all services"
	@echo "  make ps             - Show running containers"
	@echo "  make clean          - Remove all containers, volumes, and images"
	@echo "  make test           - Run tests (host maven)"
	@echo "  make build-local    - Build JAR locally (without Docker)"
	@echo "  make up-audit       - Start audit stack (audit-postgres + audit-service)"
	@echo "  make logs-audit     - Show audit-service logs"
	@echo "  make test-audit     - Run audit-service tests (host maven)"

# Build Docker images (uses cached layers when possible — fast on repeat builds)
build:
	docker-compose -f ci/docker-compose.yml build

# Force a full rebuild with no layer cache (use after dependency or Dockerfile changes)
rebuild:
	docker-compose -f ci/docker-compose.yml build --no-cache

# Start all services
up:
	docker-compose -f ci/docker-compose.yml up -d

# Stop all services
down:
	docker-compose -f ci/docker-compose.yml down

# Restart all services (rebuilds and restarts)
restart: build down up

# Build and start all services
start: build up

# Show logs
logs:
	docker-compose -f ci/docker-compose.yml logs -f $(c)

# Show running containers
ps:
	docker-compose -f ci/docker-compose.yml ps

# Clean everything
clean:
	docker-compose -f ci/docker-compose.yml down -v --remove-orphans
	docker system prune -f
	@echo "All containers, volumes, and unused images removed"

# Run tests on the host (requires local Maven; unit/slice tests don't need DB or S3)
test:
	mvn test

# Build locally
build-local:
	./mvnw clean package -DskipTests

#Build frontend
build-front:
	cd frontend && npm run dev

# Start audit-service stack (independent of the main app)
up-audit:
	docker-compose -f ci/docker-compose.yml up -d audit-postgres audit-service

# Show audit-service logs
logs-audit:
	docker-compose -f ci/docker-compose.yml logs -f audit-service

# Run audit-service tests on the host (Testcontainers поднимает свой postgres)
test-audit:
	mvn -f audit-service/pom.xml test