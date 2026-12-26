LINDERA_LUCENE_VERSION ?= $(shell sed -n 's:^  <version>\(.*\)</version>$$:\1:p' pom.xml)
MVN := ./mvnw -B -ntp

.DEFAULT_GOAL := help

.PHONY: clean format lint test tag help

clean: ## Clean the project
	$(MVN) clean

format: ## Format the code
	$(MVN) spotless:apply

lint: ## Check the format and the Javadoc
	$(MVN) spotless:check
	$(MVN) javadoc:javadoc

test: ## Build the project and run the tests
	$(MVN) verify

tag: ## Make a new tag for the current version, which starts a release
	git tag v$(LINDERA_LUCENE_VERSION)
	git push origin v$(LINDERA_LUCENE_VERSION)

help: ## Show help
	@echo "Available targets:"
	@grep -E '^[a-zA-Z0-9_-]+:.*?## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  %-15s %s\n", $$1, $$2}'
