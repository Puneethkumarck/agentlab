package com.agentlab.repodesk.domain.exceptions;

import com.agentlab.repodesk.domain.repository.CappedText;

import lombok.Getter;

import java.util.regex.Pattern;

@Getter
public final class GitHubClientException extends RuntimeException {

  public static final String NO_VALID_TOKEN = "no valid token";

  private static final int MAX_REASON_CHARS = 500;
  private static final Pattern ACCESS_DENIED =
      Pattern.compile(
          ": (?:401|403|429) |\\brate limit|" + NO_VALID_TOKEN, Pattern.CASE_INSENSITIVE);

  private final boolean accessDenied;

  private GitHubClientException(String message, boolean accessDenied) {
    super(message);
    this.accessDenied = accessDenied;
  }

  public static GitHubClientException refused(String tool, String reason) {
    return new GitHubClientException(
        "GitHub refused " + tool + ": " + CappedText.of(reason, MAX_REASON_CHARS).text(),
        ACCESS_DENIED.matcher(reason).find());
  }
}
