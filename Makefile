.DEFAULT_GOAL := help

GRADLE ?= ./gradlew
COMPOSE ?= docker compose
PYTHON ?= python3

.PHONY: help build test format format-check images up stop ps logs health smoke

help:
	@printf '%s\n' \
		'make build                 Build and check all Gradle modules' \
		'make test                  Run all Gradle tests' \
		'make format                Format Java sources in all Gradle modules' \
		'make format-check          Check Java formatting in all Gradle modules' \
		'make images                Build the application and gateway images' \
		'make up                    Build images and start the Compose stack' \
		'make stop                  Stop the Compose stack' \
		'make ps                    Show Compose service status' \
		'make logs [SERVICE=name]   Follow logs for all services or one service' \
		'make health                Check gateway readiness on localhost:8080' \
		'make smoke                 Run smoke checks against the running stack'

build:
	$(GRADLE) build

test:
	$(GRADLE) test

format:
	$(GRADLE) spotlessApply

format-check:
	$(GRADLE) spotlessCheck

images:
	$(COMPOSE) build accounts api-gateway

up: images
	$(COMPOSE) up -d --remove-orphans

stop:
	$(COMPOSE) stop

ps:
	$(COMPOSE) ps

logs:
	$(COMPOSE) logs -f $(SERVICE)

health:
	curl -fsS http://localhost:8080/health

smoke:
	$(PYTHON) scripts/smoke.py
