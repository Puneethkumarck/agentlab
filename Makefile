.PHONY: fmt fast check

fmt:
	./gradlew spotlessApply

fast:
	./gradlew fast

check:
	./gradlew check
