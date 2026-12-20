GRADLE := ./gradlew

# Dokka's HTML output. Generated, and wiped on every run, so nothing hand-written belongs here — the module and
# package overviews that feed it live in dokka/.
DOCS_DIR := docs

.PHONY: server-docs server-docs-open server-docs-clean server-test server-test-class server-test-method \
	server-test-file server-test-package server-test-class-coverage server-test-method-coverage \
	server-test-file-coverage server-test-live server-lint server-format server-publish server-publish-local

server-docs:
	$(GRADLE) dokkaGenerate

server-docs-open: server-docs
	open $(DOCS_DIR)/index.html

server-docs-clean:
	$(GRADLE) clean
	rm -rf $(DOCS_DIR)

server-test:
	$(GRADLE) test

# Calls the real Steam Web API, so it needs STEAM_API_KEY in the environment or in .env, and skips every test without it.
server-test-live:
	$(GRADLE) test --rerun --tests "io.github.yesitskev.ksteampowered.SteamPoweredLiveTest"

server-test-class:
	$(GRADLE) test --tests "$(TEST_CLASS)"

server-test-method:
	$(GRADLE) test --tests "$(subst #,.,$(TEST_METHOD))"

server-test-file:
	$(GRADLE) test --tests "$(TEST_FILE)"

server-test-package:
	$(GRADLE) test --tests "$(TEST_PACKAGE).*"

# The coverage reports land in build/reports/kover/html.
server-test-class-coverage:
	$(GRADLE) test --tests "$(TEST_CLASS)" koverHtmlReport

server-test-method-coverage:
	$(GRADLE) test --tests "$(subst #,.,$(TEST_METHOD))" koverHtmlReport

server-test-file-coverage:
	$(GRADLE) test --tests "$(TEST_FILE)" koverHtmlReport

server-lint:
	$(GRADLE) ktlintCheck

server-format:
	$(GRADLE) ktlintFormat

# Uploads a deployment to Maven Central without releasing it, leaving the last step to the portal. Releasing is
# the release workflow's job, and is irreversible. Needs mavenCentralUsername/mavenCentralPassword and a signing
# key in ~/.gradle/gradle.properties.
server-publish:
	$(GRADLE) publishToMavenCentral

server-publish-local:
	$(GRADLE) publishToMavenLocal
