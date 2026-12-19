package com.agentlab.platform.stage;

import static com.agentlab.platform.stage.StageFixtures.BERTHS;
import static com.agentlab.platform.stage.StageFixtures.FREE_RULE;
import static com.agentlab.platform.stage.StageFixtures.MISSING_FREE;
import static com.agentlab.platform.stage.StageFixtures.TOO_MANY_FREE;
import static com.agentlab.platform.stage.StageFixtures.VALID;
import static com.agentlab.platform.stage.StageFixtures.WITHOUT_FREE;
import static com.agentlab.platform.stage.StageFixtures.berths;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.model.ScriptedChatModel;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class StageOutputTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final StageOutput<Berths> output = berths();
  private final Locale hostLocale = Locale.getDefault();

  @AfterEach
  void restoreLocale() {
    Locale.setDefault(hostLocale);
  }

  @Test
  void shouldDescribeTheRecordInItsOwnOrderWithNullableFieldsOptional() {
    // given
    var expected =
        """
        {"$schema":"https://json-schema.org/draft/2020-12/schema","type":"object","properties":{\
        "ships":{"type":"array","items":{"type":"object","properties":{\
        "name":{"type":"string"},"cargo":{"type":"string","enum":["GRAIN","TIMBER"]}},\
        "required":["name","cargo"],"additionalProperties":false}},\
        "free":{"type":"integer","format":"int32"},"note":{"type":"string"}},\
        "required":["ships","free"],"additionalProperties":false}\
        """;

    // when
    var schema = JSON.writeValueAsString(JSON.readTree(output.schema()));

    // then
    assertThat(schema).isEqualTo(expected);
  }

  @Test
  void shouldReadAValidReply() {
    // when
    var reply = output.read(ScriptedChatModel.text(VALID));

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
  }

  @ParameterizedTest
  @MethodSource("invalidReplies")
  void shouldNameWhatIsWrongWithAnInvalidReply(String text, List<String> problems) {
    // when
    var reply = output.read(ScriptedChatModel.text(text));

    // then
    assertThat(reply).isEqualTo(new StageReply.Invalid<>(problems));
  }

  static List<Arguments> invalidReplies() {
    return List.of(
        Arguments.of(WITHOUT_FREE, List.of(": " + MISSING_FREE)),
        Arguments.of("null", List.of(": null found, object expected")),
        Arguments.of(
            "{\"ships\":[{\"name\":\"Alba\",\"cargo\":\"COAL\"}],\"free\":2}",
            List.of(
                "/ships/0/cargo: does not have a value in the enumeration [\"GRAIN\", \"TIMBER\"]")),
        Arguments.of(
            "{\"ships\":[],\"free\":30000000000}",
            List.of("the reply does not fit the expected types")),
        Arguments.of("Two berths are free.", List.of("the reply is not one JSON object")),
        Arguments.of(VALID + " Anything else?", List.of("the reply is not one JSON object")),
        Arguments.of(TOO_MANY_FREE, List.of(FREE_RULE)),
        Arguments.of(" ", List.of("the reply was empty")));
  }

  @Test
  void shouldReadAnEnumValueInAnyLetterCase() {
    // when
    var reply = output.read(ScriptedChatModel.text(VALID.replace("GRAIN", "Grain")));

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
  }

  @Test
  void shouldNameOnlyTheOtherProblemsWhenAnEnumValueDiffersInLetterCase() {
    // when
    var reply =
        output.read(
            ScriptedChatModel.text("{\"ships\":[{\"name\":\"Alba\",\"cargo\":\"grain\"}]}"));

    // then
    assertThat(reply).isEqualTo(new StageReply.Invalid<>(List.of(": " + MISSING_FREE)));
  }

  @Test
  void shouldNameProblemsInEnglishWhateverTheHostsLanguage() {
    // given
    Locale.setDefault(Locale.GERMAN);

    // when
    var reply = berths().read(ScriptedChatModel.text(WITHOUT_FREE));

    // then
    assertThat(reply).isEqualTo(new StageReply.Invalid<>(List.of(": " + MISSING_FREE)));
  }

  @Test
  void shouldNotParseACutOffReplyEvenWhenItsTextIsValid() {
    // when
    var reply = output.read(ScriptedChatModel.cutOff(VALID));

    // then
    assertThat(reply)
        .isEqualTo(
            new StageReply.Invalid<>(
                List.of("the reply was cut off at the output token limit; give a shorter reply")));
  }

  @Test
  void shouldTreatAMissingReplyAsEmpty() {
    // when
    var reply = output.read(null);

    // then
    assertThat(reply).isEqualTo(new StageReply.Invalid<>(List.of("the reply was empty")));
  }
}
