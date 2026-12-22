package com.agentlab.regulation.domain.answer;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

@Component
public class AnswerValidator {

  static final int MAX_MISSING_PART_CHARS = 200;

  public List<String> problems(FinalAnswer answer, GivenProvisions given, int step) {
    var problems = new ArrayList<String>();
    var missingPart = answer.missingPart();
    if (answer.claims().isEmpty() && missingPart == null) {
      problems.add("The answer has neither claims nor notFound");
    }
    if (!answer.claims().isEmpty() && missingPart != null) {
      problems.add("The answer has both claims and notFound; give one of them");
    }
    if (missingPart != null && missingPart.length() > MAX_MISSING_PART_CHARS) {
      problems.add(
          "notFound is longer than %d characters; name the part in a few words"
              .formatted(MAX_MISSING_PART_CHARS));
    }
    outsideActProblem(answer, given).ifPresent(problems::add);
    IntStream.rangeClosed(1, answer.claims().size())
        .forEach(number ->
            problems.addAll(claimProblems(number, answer.claims().get(number - 1), given, step)));
    return List.copyOf(problems);
  }

  private static Optional<String> outsideActProblem(FinalAnswer answer, GivenProvisions given) {
    var act = answer.outsideAct();
    if (act == null) {
      return Optional.empty();
    }
    if (answer.missingPart() == null) {
      return Optional.of("outsideAct goes only with notFound");
    }
    return given.outsideAct(act).isPresent()
        ? Optional.empty()
        : Optional.of(
            "outsideAct \"%s\" is in no text this run showed you; name an act as a provision writes it, or leave it out"
                .formatted(act));
  }

  private static List<String> claimProblems(
      int number, Claim claim, GivenProvisions given, int step) {
    var noText =
        claim.text().isBlank()
            ? Stream.of("Claim %d has no text".formatted(number))
            : Stream.<String>empty();
    var noCitation =
        claim.citations().isEmpty()
            ? Stream.of("Claim %d cites nothing".formatted(number))
            : Stream.<String>empty();
    var wrongCitations =
        claim.citations().stream()
            .flatMap(citation -> citationProblem(citation, given, step).stream())
            .map(problem -> "Claim %d cites %s".formatted(number, problem));
    return Stream.of(noText, noCitation, wrongCitations).flatMap(problem -> problem).toList();
  }

  private static Optional<String> citationProblem(
      String citation, GivenProvisions given, int step) {
    var address = ProvisionAddress.read(citation);
    if (address.isEmpty()) {
      return Optional.of(
          "\"%s\", which is not an address such as a tool returns".formatted(citation));
    }
    return address.flatMap(read -> given.inFullBefore(step, read)).isPresent()
        ? Optional.empty()
        : Optional.of(
            "%s, which this run did not give you in full before the answer"
                .formatted(address.get()));
  }
}
