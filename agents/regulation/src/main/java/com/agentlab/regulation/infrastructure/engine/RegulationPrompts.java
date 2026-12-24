package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.application.config.AnswerProperties.Variant;
import com.agentlab.regulation.domain.answer.CitableActs;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.search.SearchResult;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class RegulationPrompts {

  private static final String SYSTEM = "regulation-system";
  private static final String QUESTION = "regulation-question";
  private static final String PROVISIONS = "regulation-provisions";
  private static final String PROVISIONS_SLOT = "%PROVISIONS%";
  private static final Pattern LINE_OF_AN_ACT = Pattern.compile("(?m)^.*%KEY%.*$");
  private static final String QUESTION_SLOT = "%QUESTION%";

  private final PromptRegistry prompts;
  private final AnswerProperties properties;

  String system() {
    return prompts.load(SYSTEM, properties.systemVersion()).text();
  }

  String user(Question question, CitableActs acts) {
    var template = prompts.load(QUESTION, properties.prompt().questionVersion()).text();
    return LINE_OF_AN_ACT
        .matcher(template)
        .replaceAll(line -> Matcher.quoteReplacement(listed(line.group(), question, acts)))
        .replace(QUESTION_SLOT, Fence.escape(question.text()));
  }

  String user(Question question, CitableActs acts, List<SearchResult> provisions) {
    var given =
        provisions.stream().map(RegulationPrompts::written).collect(Collectors.joining("\n\n"));
    return prompts
            .load(PROVISIONS, properties.prompt().provisionsVersion())
            .text()
            .replace(PROVISIONS_SLOT, Fence.escape(given))
            .strip()
        + "\n\n"
        + user(question, acts);
  }

  String versions() {
    var always =
        "%s@%s,%s@%s"
            .formatted(
                SYSTEM,
                properties.systemVersion(),
                QUESTION,
                properties.prompt().questionVersion());
    return properties.variant() == Variant.ONE_SEARCH
        ? always + ",%s@%s".formatted(PROVISIONS, properties.prompt().provisionsVersion())
        : always;
  }

  private static String written(SearchResult provision) {
    return "address: %s\npinpoint: %s\narticle: %s\ntext: %s"
        .formatted(
            provision.address(), provision.pinpoint(), provision.articleTitle(), provision.text());
  }

  private static String listed(String line, Question question, CitableActs acts) {
    return acts.acts().stream()
        .filter(act -> question.mayUse(act.key()))
        .map(act -> filled(line, act))
        .collect(Collectors.joining("\n"));
  }

  private static String filled(String line, ActDetails act) {
    return line.replace("%KEY%", act.key())
        .replace("%ACT%", act.shortName())
        .replace("%JURISDICTION%", act.jurisdiction())
        .replace("%TITLE%", act.title())
        .replace("%VERSION%", act.version().toString());
  }
}
