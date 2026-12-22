package com.agentlab.regulation.domain.answer;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

public record SavedRun(
    SavedRunId id,
    @Nullable Question question,
    String questionHash,
    String versions,
    @Nullable AnswerRun outcome,
    boolean isGoing,
    @Nullable BranchPoint origin) {

  public static SavedRun begun(SavedRunId id, Question question, String versions) {
    return new SavedRun(id, question, hash(question), versions, null, false, null);
  }

  public SavedRun from(BranchPoint point) {
    return new SavedRun(id, question, questionHash, versions, outcome, isGoing, point);
  }

  public SavedRun endedWith(AnswerRun end) {
    return new SavedRun(id, question, questionHash, versions, end, false, origin);
  }

  public SavedRun stillGoing() {
    return new SavedRun(id, question, questionHash, versions, null, true, origin);
  }

  public boolean asks(Question question) {
    return questionHash.equals(hash(question));
  }

  private static String hash(Question question) {
    var acts = question.acts().stream().distinct().sorted().collect(Collectors.joining(","));
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest((acts + "\n" + question.text()).getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("Every Java runtime has SHA-256", impossible);
    }
  }
}
