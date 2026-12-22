package com.agentlab.regulation.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.answer.Citation;
import com.agentlab.regulation.domain.answer.CitedClaim;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
final class AnswerText {

  private static final String NOT_FOUND = "Not found: ";
  private static final String OUTSIDE_ACT = "Outside act: ";

  static String of(List<CitedClaim> claims, List<Citation> sources) {
    return claims.stream()
        .map(
            claim -> claim.text() + " " + claim.citations().stream().map(sources::indexOf).toList())
        .collect(Collectors.joining("\n"));
  }

  static String notFound(String missingPart, @Nullable String outsideAct) {
    var missing = NOT_FOUND + missingPart.replaceAll("\\R", " ");
    return outsideAct == null ? missing : missing + "\n" + OUTSIDE_ACT + outsideAct;
  }

  static Optional<String> outsideAct(@Nullable String answer) {
    return Optional.ofNullable(answer).stream()
        .flatMap(String::lines)
        .filter(line -> line.startsWith(OUTSIDE_ACT))
        .map(line -> line.substring(OUTSIDE_ACT.length()))
        .findFirst();
  }
}
