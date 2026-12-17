package com.agentlab.research.domain.report;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class ReportValidator {

  static final int MAX_MISSING_PART_CHARS = 200;

  public ReportValidation validate(FinalAnswer answer, List<Source> sources) {
    var missingPart = answer.missingPart();
    return new ReportValidation(
        List.copyOf(
            missingPart == null
                ? answeredProblems(answer, sources)
                : notAnswerableProblems(answer, missingPart)));
  }

  private static List<String> notAnswerableProblems(FinalAnswer answer, String missingPart) {
    var problems = new ArrayList<String>();
    if (!answer.answer().isBlank()) {
      problems.add("A not-answerable final answer carries no answer text");
    }
    if (!answer.citations().isEmpty()) {
      problems.add("A not-answerable final answer carries no citations");
    }
    if (missingPart.length() > MAX_MISSING_PART_CHARS) {
      problems.add(
          "The missing part is longer than %d characters; name it in a few words"
              .formatted(MAX_MISSING_PART_CHARS));
    }
    return problems;
  }

  private static List<String> answeredProblems(FinalAnswer answer, List<Source> sources) {
    var problems = new ArrayList<String>();
    if (answer.answer().isBlank()) {
      problems.add("The answer is empty");
    }
    if (answer.citations().isEmpty()) {
      problems.add("The answer cites no source");
    }
    answer.citations().stream()
        .filter(citation -> citation.source() < 0 || citation.source() >= sources.size())
        .forEach(citation ->
            problems.add(
                "Citation %d points to no source fetched in this run"
                    .formatted(citation.source())));
    return problems;
  }
}
