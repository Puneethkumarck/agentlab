package com.agentlab.newsdesk.test.fixtures;

import static com.agentlab.newsdesk.test.config.StartedNewsdesk.CHANNEL;
import static com.agentlab.platform.slack.test.SlackAction.announced;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.slack.test.SlackAction;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class DigestMessageFixtures {

  public static final SlackAction NO_NEWS_ON_THE_THIRD =
      announced(CHANNEL, "No stablecoin news on 3 February 2026.");
  public static final SlackAction NEWS_OF_THE_TENTH =
      announced(CHANNEL, "Stablecoin news of 10 February 2026");
  public static final SlackAction TOO_MANY_GAPS_ON_THE_ELEVENTH =
      announced(CHANNEL, "No digest of 11 February 2026: too much of its news is missing.");
}
