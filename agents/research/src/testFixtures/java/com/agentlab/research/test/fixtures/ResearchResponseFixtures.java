package com.agentlab.research.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.ApiError;
import com.agentlab.research.api.model.ResearchResponse;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class ResearchResponseFixtures {

  public static final String VALIDATION_DOCS =
      "https://github.com/Puneethkumarck/agentlab/blob/main/agents/research/ERRORS.md#agl-res-0003";

  public static ResearchResponse guardTripped(UUID runId) {
    return new ResearchResponse(RunOutcome.GUARD_TRIPPED, "AGL-RES-0010", runId, null, null);
  }

  public static Reply badRequest(Map<String, List<String>> errors) {
    return new Reply(
        400,
        null,
        new ApiError(
            "AGL-RES-0003",
            "Bad Request",
            "Request validation failed",
            new ApiError.Detail(VALIDATION_DOCS, errors)));
  }

  public record Reply(int status, @Nullable ResearchResponse research, @Nullable ApiError error) {}
}
