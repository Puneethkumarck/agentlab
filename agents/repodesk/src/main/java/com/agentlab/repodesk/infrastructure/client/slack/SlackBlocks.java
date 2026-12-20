package com.agentlab.repodesk.infrastructure.client.slack;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.repodesk.domain.answer.AnswerTable;
import com.agentlab.repodesk.domain.channel.Reply;

import com.slack.api.model.block.LayoutBlock;
import com.slack.api.model.block.SectionBlock;
import com.slack.api.model.block.TableBlock;
import com.slack.api.model.block.TableBlock.ColumnSetting;
import com.slack.api.model.block.composition.MarkdownTextObject;
import com.slack.api.model.block.composition.RawTextObject;
import com.slack.api.model.block.composition.TableCell;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
final class SlackBlocks {

  private static final int MAX_SECTION_CHARS = 3000;

  static List<LayoutBlock> of(Reply reply) {
    var table = reply.table();
    if (table == null) {
      return List.of();
    }
    var blocks = new ArrayList<LayoutBlock>();
    blocks.add(section(SlackText.answer(reply)));
    blocks.add(table(table));
    sections(SlackText.afterAnswer(reply)).forEach(blocks::add);
    return List.copyOf(blocks);
  }

  private static TableBlock table(AnswerTable table) {
    return TableBlock.builder()
        .columnSettings(
            table.columns().stream()
                .map(_ -> ColumnSetting.builder().isWrapped(true).build())
                .toList())
        .rows(
            Stream.concat(Stream.of(table.columns()), table.rows().stream())
                .map(SlackBlocks::row)
                .toList())
        .build();
  }

  private static List<TableCell> row(List<String> cells) {
    return cells.stream()
        .<TableCell>map(cell -> RawTextObject.builder().text(cell).build())
        .toList();
  }

  private static List<LayoutBlock> sections(String text) {
    var sections = new ArrayList<LayoutBlock>();
    var part = new StringBuilder();
    for (var line : text.lines().toList()) {
      if (!part.isEmpty() && part.length() + line.length() >= MAX_SECTION_CHARS) {
        sections.add(section(part.toString()));
        part.setLength(0);
      }
      part.append(part.isEmpty() ? "" : "\n").append(line);
    }
    if (!part.toString().isBlank()) {
      sections.add(section(part.toString()));
    }
    return sections;
  }

  private static SectionBlock section(String text) {
    return SectionBlock.builder()
        .text(MarkdownTextObject.builder().text(text).verbatim(true).build())
        .expand(true)
        .build();
  }
}
