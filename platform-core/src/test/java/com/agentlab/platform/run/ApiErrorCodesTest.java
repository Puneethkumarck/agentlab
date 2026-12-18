package com.agentlab.platform.run;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ApiErrorCodesTest {

  private final Locale defaultLocale = Locale.getDefault();

  @AfterEach
  void restoreDefaultLocale() {
    Locale.setDefault(defaultLocale);
  }

  private final ApiErrorCodes codes = new ApiErrorCodes("RES");

  @Test
  void shouldBuildTheRequestAndModelCodesFromThePrefix() {
    // when
    var shared =
        List.of(
            codes.invalidAnswer(),
            codes.modelUnavailable(),
            codes.invalidRequest(),
            codes.internalError());

    // then
    assertThat(shared)
        .containsExactly("AGL-RES-0001", "AGL-RES-0002", "AGL-RES-0003", "AGL-RES-0004");
  }

  @Test
  void shouldGiveTheCodeOfEveryRunOutcome() {
    // when
    Map<RunOutcome, Optional<String>> byOutcome =
        Arrays.stream(RunOutcome.values())
            .collect(Collectors.toMap(Function.identity(), codes::of));

    // then
    assertThat(byOutcome)
        .isEqualTo(
            Map.of(
                RunOutcome.ANSWERED, Optional.empty(),
                RunOutcome.INVALID_ANSWER, Optional.of("AGL-RES-0001"),
                RunOutcome.NOT_FOUND, Optional.of("AGL-RES-0005"),
                RunOutcome.STEP_LIMIT, Optional.of("AGL-RES-0006"),
                RunOutcome.BUDGET_EXHAUSTED, Optional.of("AGL-RES-0007"),
                RunOutcome.TIMEOUT, Optional.of("AGL-RES-0008"),
                RunOutcome.STAGNATED, Optional.of("AGL-RES-0009"),
                RunOutcome.GUARD_TRIPPED, Optional.of("AGL-RES-0010"),
                RunOutcome.MODEL_REFUSED, Optional.of("AGL-RES-0011")));
  }

  @Test
  void shouldBuildAnAgentsOwnCodeAfterTheSharedRange() {
    // when
    var own = codes.code(200);

    // then
    assertThat(own).isEqualTo("AGL-RES-0200");
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 1, 99, 100, 101, 150, 199, 10000})
  void shouldRejectOwnCodeOutsideItsRange(int number) {
    // when/then
    assertThatThrownBy(() -> codes.code(number))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "Agent error code number must be 200 to 9999 (1-99 are shared, 101-199 are tool errors): "
                + number);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "res", "R1"})
  void shouldRejectPrefixThatIsNotCapitalLetters(String prefix) {
    // when/then
    assertThatThrownBy(() -> new ApiErrorCodes(prefix))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("API error code prefix must be capital letters: " + prefix);
  }

  @Test
  void shouldFormatCodesWithLatinDigitsWhateverTheDefaultLocale() {
    // given
    Locale.setDefault(Locale.forLanguageTag("ar-SA-u-nu-arab"));

    // when
    var code = new ApiErrorCodes("RES").modelUnavailable();

    // then
    assertThat(code).isEqualTo("AGL-RES-0002");
  }
}
