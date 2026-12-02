.PHONY: help check up down test e2e load forward share demo status eureka rabbit

help:
	@echo "make check    verify the required tools are installed"
	@echo "make up       start Minikube and deploy everything"
	@echo "make forward  open the app on http://localhost:8080 (leave it running)"
	@echo "make test     run the JUnit tests of every service"
	@echo "make e2e      run live checks against the running cluster"
	@echo "make load     run the k6 load test inside the cluster"
	@echo "make share    open a public link to the running app"
	@echo "make demo     show nodes, pods, services, Eureka and scale the canvas"
	@echo "make eureka   open the Eureka dashboard on http://localhost:8761"
	@echo "make rabbit   open the RabbitMQ dashboard on http://localhost:15672"
	@echo "make status   show what is running"
	@echo "make down     delete the Minikube cluster"

check:
	bash scripts/check.sh

up:
	bash scripts/up.sh

down:
	bash scripts/down.sh

forward:
	bash scripts/forward.sh

test:
	mvn -q -B test
	@echo "All service tests passed"

e2e:
	bash scripts/e2e.sh

load:
	bash scripts/loadtest.sh

share:
	bash scripts/share.sh

demo:
	bash scripts/demo.sh

eureka:
	kubectl -n pixelwall port-forward svc/discovery-server 8761:8761

rabbit:
	kubectl -n pixelwall port-forward svc/rabbitmq 15672:15672

status:
	kubectl -n pixelwall get pods,svc,hpa -o wide
