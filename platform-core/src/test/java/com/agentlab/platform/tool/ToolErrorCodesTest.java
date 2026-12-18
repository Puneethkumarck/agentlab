package com.agentlab.platform.tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ToolErrorCodesTest {

  private final Locale defaultLocale = Locale.getDefault();

  @AfterEach
  void restoreDefaultLocale() {
    Locale.setDefault(defaultLocale);
  }

  private final ToolErrorCodes codes = new ToolErrorCodes("RES");

  @Test
  void shouldBuildTheGenericCodesFromThePrefix() {
    // when
    var generic =
        List.of(
            codes.invalidArgument(),
            codes.notFound(),
            codes.sourceUnavailable(),
            codes.sourceRejected(),
            codes.unusableResponse(),
            codes.unknownTool(),
            codes.failed());

    // then
    assertThat(generic)
        .containsExactly(
            "AGL-RES-0101",
            "AGL-RES-0102",
            "AGL-RES-0103",
            "AGL-RES-0104",
            "AGL-RES-0105",
            "AGL-RES-0106",
            "AGL-RES-0107");
  }

  @Test
  void shouldBuildAnAgentsOwnCode() {
    // when
    var own = codes.code(108);

    // then
    assertThat(own).isEqualTo("AGL-RES-0108");
  }

  @ParameterizedTest
  @ValueSource(ints = {4, 100, 200})
  void shouldRejectNumberOutsideToolRange(int number) {
    // when/then
    assertThatThrownBy(() -> codes.code(number))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Tool error code number out of range: " + number);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "res", "R1", "AGL-RES"})
  void shouldRejectPrefixThatIsNotCapitalLetters(String prefix) {
    // when/then
    assertThatThrownBy(() -> new ToolErrorCodes(prefix))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Tool error code prefix must be capital letters: " + prefix);
  }

  @Test
  void shouldFormatCodesWithLatinDigitsWhateverTheDefaultLocale() {
    // given
    Locale.setDefault(Locale.forLanguageTag("ar-SA-u-nu-arab"));

    // when
    var code = new ToolErrorCodes("RES").notFound();

    // then
    assertThat(code).isEqualTo("AGL-RES-0102");
  }
}
