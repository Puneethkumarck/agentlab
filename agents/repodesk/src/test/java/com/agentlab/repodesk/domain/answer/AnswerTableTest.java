package com.agentlab.repodesk.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class AnswerTableTest {

  @Test
  void shouldTidyItsCells() {
    // when
    var table =
        AnswerTable.of(
            List.of(" Setting ", "Value"),
            List.of(Arrays.asList("`max-steps`", null), List.of("two\n lines", " ")));

    // then
    assertThat(table)
        .isEqualTo(
            new AnswerTable(
                List.of("Setting", "Value"),
                List.of(List.of("max-steps", "-"), List.of("two lines", "-"))));
  }

  @Test
  void shouldNameTheColumnOfEachValueInItsText() {
    // given
    var table =
        new AnswerTable(
            List.of("Issue", "State"), List.of(List.of("#1", "open"), List.of("#2", "closed")));

    // when
    var text = table.asText();

    // then
    assertThat(text).isEqualTo("- Issue: #1; State: open\n- Issue: #2; State: closed");
  }
}
