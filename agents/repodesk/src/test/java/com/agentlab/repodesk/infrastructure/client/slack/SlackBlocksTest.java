package com.agentlab.repodesk.infrastructure.client.slack;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.answer.AnswerTable;
import com.agentlab.repodesk.domain.channel.Reply;

import com.slack.api.model.block.SectionBlock;

import java.util.List;

import org.junit.jupiter.api.Test;

class SlackBlocksTest {

  @Test
  void shouldSplitALongAnswerBesideATableIntoSections() {
    // given
    var table = new AnswerTable(List.of("Agent", "Steps"), List.of(List.of("research", "10")));
    var reply =
        new Reply("Plain.", ("- " + "x".repeat(97) + "\n").repeat(40), table, List.of(), "");

    // when
    var blocks = SlackBlocks.of(reply);

    // then
    assertThat(blocks)
        .filteredOn(SectionBlock.class::isInstance)
        .extracting(block -> ((SectionBlock) block).getText().getText().length())
        .hasSize(2)
        .allMatch(length -> length <= 3000);
  }
}
