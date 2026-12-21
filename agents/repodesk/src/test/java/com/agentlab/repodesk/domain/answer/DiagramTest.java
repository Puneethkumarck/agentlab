package com.agentlab.repodesk.domain.answer;

import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.DIAGRAM;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.answer.Diagram.Arrow;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class DiagramTest {

  @Test
  void shouldDescribeEveryArrow() {
    // when
    var text = DIAGRAM.asText();

    // then
    assertThat(text).isEqualTo("Question to Opus; Opus to Answer: works");
  }

  @Test
  void shouldTidyItsNames() {
    // when
    var diagram =
        Diagram.of(
            Arrays.asList(" `Slack`\n app", "Post\u202egres", null),
            List.of(Arrow.of("`Slack` app", "Post gres", "bob`@`example.com")));

    // then
    assertThat(diagram)
        .isEqualTo(
            new Diagram(
                List.of("Slack app", "Post gres", ""),
                List.of(new Arrow("Slack app", "Post gres", "bob @ example.com"))));
  }
}
