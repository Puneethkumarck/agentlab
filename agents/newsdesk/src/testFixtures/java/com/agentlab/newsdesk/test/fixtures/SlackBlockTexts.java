package com.agentlab.newsdesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.slack.api.model.block.HeaderBlock;
import com.slack.api.model.block.LayoutBlock;
import com.slack.api.model.block.SectionBlock;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class SlackBlockTexts {

  public static List<String> texts(List<LayoutBlock> blocks) {
    return blocks.stream().map(SlackBlockTexts::text).toList();
  }

  private static String text(LayoutBlock block) {
    return block instanceof HeaderBlock header
        ? header.getText().getText()
        : ((SectionBlock) block).getText().getText();
  }
}
