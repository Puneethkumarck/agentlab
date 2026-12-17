package com.agentlab.research.domain.report;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class ReportValidator {

  public ReportValidation validate(FinalAnswer answer, List<Source> sources) {
    var problems = new ArrayList<String>();
    if (answer.isNotAnswerable()) {
      if (!answer.answer().isBlank()) {
        problems.add("A not-answerable final answer carries no answer text");
      }
      if (!answer.citations().isEmpty()) {
        problems.add("A not-answerable final answer carries no citations");
      }
      return new ReportValidation(List.copyOf(problems));
    }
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
    return new ReportValidation(List.copyOf(problems));
  }
}
