package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.Grader;
import com.agentlab.platform.eval.SourceEvidence;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

record CitationGrader(AnswerKey key) implements Grader {

  @Override
  public Optional<String> failure(EvalCase evalCase, CaseRun run) {
    if (!run.answered()) {
      return Optional.empty();
    }
    var missing =
        key.of(evalCase).mustCite().stream()
            .filter(wanted -> !isCited(wanted, run.sources()))
            .map(MustCite::provision)
            .collect(Collectors.joining(", "));
    return missing.isEmpty() ? Optional.empty() : Optional.of("must cite: " + missing);
  }

  private static boolean isCited(MustCite wanted, List<SourceEvidence> sources) {
    var addresses = sources.stream().map(SourceEvidence::source).toList();
    return sources.stream().anyMatch(cited -> covers(cited, wanted))
        || (!wanted.pointsTogether().isEmpty() && addresses.containsAll(wanted.pointsTogether()));
  }

  private static boolean covers(SourceEvidence cited, MustCite wanted) {
    var citedAddress = ProvisionAddress.parse(cited.source());
    var wantedAddress = ProvisionAddress.parse(wanted.provision());
    return Places.holds(citedAddress, wantedAddress)
        || (Places.holds(wantedAddress, citedAddress)
            && cited.toolResult().contains(Objects.requireNonNull(wanted.quote())));
  }
}
