package com.agentlab.regulation.domain.exceptions;

import com.agentlab.regulation.domain.answer.BranchPoint;
import com.agentlab.regulation.domain.answer.SavedRunId;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class BranchRefusedException extends RuntimeException {

  private BranchRefusedException(String message) {
    super(message);
  }

  public static BranchRefusedException unknown(SavedRunId run) {
    return new BranchRefusedException("Run %s is not saved".formatted(run.value()));
  }

  public static BranchRefusedException stillGoing(SavedRunId run) {
    return new BranchRefusedException(
        "Run %s is still going; branch once it has ended".formatted(run.value()));
  }

  public static BranchRefusedException withoutQuestion(SavedRunId run) {
    return new BranchRefusedException(
        "Run %s was saved without its question".formatted(run.value()));
  }

  public static BranchRefusedException otherVersions(SavedRunId run) {
    return new BranchRefusedException(
        "Run %s was saved with other models, another prompt or another corpus; ask its question again to branch from it"
            .formatted(run.value()));
  }

  public static BranchRefusedException noStep(BranchPoint point, int steps) {
    return new BranchRefusedException(
        steps == 0
            ? "Run %s has no saved step".formatted(point.run().value())
            : "Run %s has no step %d; its steps are 0 to %d"
                .formatted(point.run().value(), point.step(), steps - 1));
  }

  public static BranchRefusedException ended(BranchPoint point) {
    return new BranchRefusedException(
        "Run %s ended with step %d; branch from an earlier one"
            .formatted(point.run().value(), point.step()));
  }

  public static BranchRefusedException noLookup(BranchPoint point) {
    return new BranchRefusedException(
        "Step %d is no lookup, so it has no result to change".formatted(point.step()));
  }

  public static BranchRefusedException tooLong(int characters, int most) {
    return new BranchRefusedException(
        "The changed result has %d characters; a lookup gives at most %d"
            .formatted(characters, most));
  }

  public static BranchRefusedException chooseALookup(BranchPoint point, List<String> tools) {
    return new BranchRefusedException(
        "Step %d holds these lookups: %s; choose one by its number"
            .formatted(
                point.step(),
                IntStream.range(0, tools.size())
                    .mapToObj(index -> "%d %s".formatted(index + 1, tools.get(index)))
                    .collect(Collectors.joining(", "))));
  }
}
