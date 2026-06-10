.DEFAULT_GOAL := help
SHELL := /bin/bash

COMPOSE := docker compose -f docker/docker-compose.yaml
MVN := mvn -f microservices/pom.xml
RUN := $(MVN) -q
LOG_DIR := logs
PIDS := $(LOG_DIR)/pids
INSTANCES ?= 3

.PHONY: help build clean up down reset connectors ps logs status \
        config-server eureka gateway order product payment \
        start scale stop restart all

help:
	@echo "Turkcell microservices — make targets"
	@echo ""
	@echo "  Build:"
	@echo "    make build         Build all modules (skip tests)"
	@echo "    make clean         mvn clean"
	@echo ""
	@echo "  Infra (docker):"
	@echo "    make up            Start postgres + kafka + connect (detached)"
	@echo "    make down          Stop docker infra"
	@echo "    make reset         Stop docker infra AND wipe volumes"
	@echo "    make connectors    Register Debezium connectors (run once services are up)"
	@echo "    make ps            docker compose ps"
	@echo ""
	@echo "  Run ONE service in THIS terminal (foreground):"
	@echo "    make config-server | eureka | gateway | order | product | payment"
	@echo ""
	@echo "  Run EVERYTHING in the background (logs in ./logs):"
	@echo "    make start         infra + all apps (single instance each)"
	@echo "    make scale         infra + config/eureka/gateway + $(INSTANCES)x order/product/payment"
	@echo "    make stop          stop all background apps"
	@echo "    make logs          tail all app logs"
	@echo "    make status        show the Eureka registry (instances per service)"
	@echo "    make all           build + up + start + register connectors"
	@echo ""
	@echo "  Override copies per service:  make scale INSTANCES=5"

# ---------- build ----------
build:
	$(MVN) -DskipTests install

clean:
	$(MVN) clean

# ---------- docker infra ----------
up:
	$(COMPOSE) up -d

down:
	$(COMPOSE) down

reset:
	$(COMPOSE) down -v

connectors:
	docker/debezium/register-connectors.sh

ps:
	$(COMPOSE) ps

# ---------- single service, foreground ----------
config-server:
	SPRING_PROFILES_ACTIVE=native $(RUN) -pl config-server spring-boot:run

eureka:
	$(RUN) -pl eureka-server spring-boot:run

gateway:
	$(RUN) -pl gateway-server spring-boot:run

order:
	$(RUN) -pl order-service spring-boot:run

product:
	$(RUN) -pl product-service spring-boot:run

payment:
	$(RUN) -pl payment-service spring-boot:run

# ---------- all in background ----------
start: up
	@mkdir -p $(LOG_DIR)
	@rm -f $(PIDS)
	@echo "==> config-server (native profile)"
	@SPRING_PROFILES_ACTIVE=native nohup $(RUN) -pl config-server spring-boot:run > $(LOG_DIR)/config-server.log 2>&1 & echo $$! >> $(PIDS)
	@echo "    waiting for config-server (8888)..."
	@for i in $$(seq 1 90); do curl -sf http://localhost:8888/actuator/health >/dev/null 2>&1 && break; sleep 2; done
	@echo "==> eureka-server"
	@nohup $(RUN) -pl eureka-server spring-boot:run > $(LOG_DIR)/eureka.log 2>&1 & echo $$! >> $(PIDS)
	@echo "    waiting for eureka (8761)..."
	@for i in $$(seq 1 90); do curl -sf http://localhost:8761/actuator/health >/dev/null 2>&1 && break; sleep 2; done
	@echo "==> order / product / payment / gateway"
	@nohup $(RUN) -pl order-service spring-boot:run > $(LOG_DIR)/order.log 2>&1 & echo $$! >> $(PIDS)
	@nohup $(RUN) -pl product-service spring-boot:run > $(LOG_DIR)/product.log 2>&1 & echo $$! >> $(PIDS)
	@nohup $(RUN) -pl payment-service spring-boot:run > $(LOG_DIR)/payment.log 2>&1 & echo $$! >> $(PIDS)
	@nohup $(RUN) -pl gateway-server spring-boot:run > $(LOG_DIR)/gateway.log 2>&1 & echo $$! >> $(PIDS)
	@echo "==> started. 'make logs' to watch, 'make connectors' once outbox tables exist, 'make stop' to stop."

scale: up
	@mkdir -p $(LOG_DIR)
	@rm -f $(PIDS)
	@echo "==> config-server (native profile)"
	@SPRING_PROFILES_ACTIVE=native nohup $(RUN) -pl config-server spring-boot:run > $(LOG_DIR)/config-server.log 2>&1 & echo $$! >> $(PIDS)
	@for i in $$(seq 1 90); do curl -sf http://localhost:8888/actuator/health >/dev/null 2>&1 && break; sleep 2; done
	@echo "==> eureka-server"
	@nohup $(RUN) -pl eureka-server spring-boot:run > $(LOG_DIR)/eureka.log 2>&1 & echo $$! >> $(PIDS)
	@for i in $$(seq 1 90); do curl -sf http://localhost:8761/actuator/health >/dev/null 2>&1 && break; sleep 2; done
	@echo "==> gateway-server"
	@nohup $(RUN) -pl gateway-server spring-boot:run > $(LOG_DIR)/gateway.log 2>&1 & echo $$! >> $(PIDS)
	@echo "==> $(INSTANCES) instance(s) each of order/product/payment (random ports, lb via Eureka)"
	@for n in $$(seq 1 $(INSTANCES)); do \
		SERVER_PORT=0 nohup $(RUN) -pl order-service spring-boot:run > $(LOG_DIR)/order-$$n.log 2>&1 & echo $$! >> $(PIDS); \
		SERVER_PORT=0 nohup $(RUN) -pl product-service spring-boot:run > $(LOG_DIR)/product-$$n.log 2>&1 & echo $$! >> $(PIDS); \
		SERVER_PORT=0 nohup $(RUN) -pl payment-service spring-boot:run > $(LOG_DIR)/payment-$$n.log 2>&1 & echo $$! >> $(PIDS); \
	done
	@echo "==> started. 'make status' to see instances, 'make connectors' to register Debezium, 'make stop' to stop."

stop:
	@-[ -f $(PIDS) ] && kill $$(cat $(PIDS)) 2>/dev/null || true
	@-pkill -f "spring-boot:run" 2>/dev/null || true
	@rm -f $(PIDS)
	@echo "Stopped all background apps."

restart: stop start

logs:
	@tail -n +1 -f $(LOG_DIR)/*.log

status:
	@curl -s http://localhost:8761/eureka/apps -H "Accept: application/json" | python3 -c "import sys,json; d=json.load(sys.stdin); apps=d.get('applications',{}).get('application',[]); apps=apps if isinstance(apps,list) else [apps]; [print('  {:16s} {} instance(s): {}'.format(a['name'], len(a['instance']) if isinstance(a['instance'],list) else 1, [i['port']['$$'] for i in (a['instance'] if isinstance(a['instance'],list) else [a['instance']])])) for a in apps]" 2>/dev/null || echo "Eureka not reachable on :8761"

all: build up
	@$(MAKE) start
	@echo "Waiting for services to create their outbox tables before registering connectors..."
	@sleep 20
	@$(MAKE) connectors
