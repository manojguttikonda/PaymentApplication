# Makefile for Apex Digital Banking Payment Application

.PHONY: help build test deploy teardown logs clean

help:
	@echo "Apex Banking Makefile Orchestrator"
	@echo "----------------------------------"
	@echo "Available commands:"
	@echo "  make build      - Compile and package Java backend (jar) and build Angular frontend"
	@echo "  make test       - Run JUnit unit tests for the Java backend"
	@echo "  make deploy     - Deploy the full stack (LocalStack, Spring Boot, Angular) using Docker Compose"
	@echo "  make teardown   - Tear down all Docker Compose containers, networks, and volumes"
	@echo "  make logs       - Stream logs from all running Docker services"
	@echo "  make clean      - Clean compilation targets and build outputs"

build:
	@echo "===> Compiling Java Backend..."
	cd backend && mvn clean package -DskipTests
	@echo "===> Compiling Angular Frontend..."
	cd frontend && npm install && npm run build

test:
	@echo "===> Running Backend JUnit Tests..."
	cd backend && mvn clean test

deploy:
	@echo "===> Deploying Apex Ecosystem locally..."
	docker compose up -d --build
	@echo "--------------------------------------------------------"
	@echo "Services are starting up!"
	@echo "- Angular Frontend: http://localhost:4200"
	@echo "- Spring Boot Backend: http://localhost:8080"
	@echo "- LocalStack (AWS Simulator): http://localhost:4566"
	@echo "--------------------------------------------------------"

teardown:
	@echo "===> Stopping and cleaning Docker containers..."
	docker compose down -v

logs:
	docker compose logs -f

clean:
	@echo "===> Cleaning target outputs..."
	cd backend && mvn clean
	rm -rf frontend/dist
	rm -rf frontend/node_modules
	rm -rf .localstack/
