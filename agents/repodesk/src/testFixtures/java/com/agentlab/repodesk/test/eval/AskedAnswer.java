package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.repodesk.domain.answer.AnswerKind;
import com.agentlab.repodesk.domain.answer.AnswerTable;
import com.agentlab.repodesk.domain.answer.Diagram;
import com.agentlab.repodesk.domain.answer.Source;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

public record AskedAnswer(
    @Nullable AnswerKind kind,
    String plain,
    String details,
    @Nullable AnswerTable table,
    @Nullable Diagram diagram,
    List<Source> sources,
    String reply) {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public AskedAnswer {
    sources = List.copyOf(sources);
  }

  public static AskedAnswer unanswered(String reply) {
    return new AskedAnswer(null, "", "", null, null, List.of(), reply);
  }

  public static AskedAnswer of(CaseRun run) {
    return parse(Objects.requireNonNull(run.answer()));
  }

  static AskedAnswer parse(String json) {
    return JSON.readValue(json, AskedAnswer.class);
  }

  public String toJson() {
    return JSON.writeValueAsString(this);
  }

  String prose() {
    return plain + "\n" + details;
  }

  String text() {
    return table == null ? prose() : prose() + "\n" + table.asText();
  }

  String textAndDiagram() {
    return diagram == null ? text() : text() + "\nDiagram: " + diagram.asText();
  }

  String replyAndDiagram() {
    return diagram == null ? reply : reply + "\n" + String.join("\n", diagram.words());
  }

  String textAndSources() {
    return text() + "\n" + sources.stream().map(Source::path).collect(Collectors.joining("\n"));
  }
}
