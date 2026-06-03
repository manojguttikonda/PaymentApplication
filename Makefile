VERSION := $(shell cat VERSION)

.PHONY: build test deploy teardown

build:
	@echo "Building version $(VERSION)..."
	cd backend && mvn clean package -DskipTests
	cd frontend && npm install && npm run build

test:
	@echo "Running backend tests..."
	cd backend && mvn test
	@echo "Running frontend lint..."
	cd frontend && npm run lint

deploy:
	@echo "Starting LocalStack and services..."
	docker-compose up -d
	@echo "Applying Terraform..."
	cd infra && terraform init && terraform apply -auto-approve

teardown:
	@echo "Tearing down..."
	docker-compose down -v
	cd infra && terraform destroy -auto-approve
