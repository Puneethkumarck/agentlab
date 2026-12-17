package com.agentlab.platform.run;

public record TokenUsage(long input, long output, long cacheRead, long cacheWrite) {

  public static final TokenUsage NONE = new TokenUsage(0, 0, 0, 0);

  public TokenUsage {
    if (input < 0 || output < 0 || cacheRead < 0 || cacheWrite < 0) {
      throw new IllegalArgumentException(
          "token counts must not be negative: TokenUsage[input=%d, output=%d, cacheRead=%d, cacheWrite=%d]"
              .formatted(input, output, cacheRead, cacheWrite));
    }
  }

  public TokenUsage plus(TokenUsage other) {
    return new TokenUsage(
        input + other.input,
        output + other.output,
        cacheRead + other.cacheRead,
        cacheWrite + other.cacheWrite);
  }
}
