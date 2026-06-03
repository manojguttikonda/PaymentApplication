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
	docker run --rm -v "$(PWD)/infra:/workspace" -w /workspace --network paymentapplication_default hashicorp/terraform:1.5.7 init
	docker run --rm -v "$(PWD)/infra:/workspace" -w /workspace --network paymentapplication_default hashicorp/terraform:1.5.7 apply -var="localstack_endpoint=http://localstack:4566" -auto-approve

teardown:
	@echo "Tearing down..."
	docker-compose down -v
	docker run --rm -v "$(PWD)/infra:/workspace" -w /workspace --network paymentapplication_default hashicorp/terraform:1.5.7 destroy -var="localstack_endpoint=http://localstack:4566" -auto-approve
