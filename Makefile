.PHONY: fmt fast check

fmt:
	./gradlew spotlessApply

# Decoy provider keys: the build must remove them from every test, so a test that sees one fails
# (ProviderKeysUnsetTest) even where no real key is exported, as in CI. They reach no paid API.
DECOY_KEYS = ANTHROPIC_API_KEY=decoy-not-a-key OPENAI_API_KEY=decoy-not-a-key NVIDIA_API_KEY=decoy-not-a-key

fast:
	$(DECOY_KEYS) ./gradlew fast

check:
	$(DECOY_KEYS) ./gradlew check
