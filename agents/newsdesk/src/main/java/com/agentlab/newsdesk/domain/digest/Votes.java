package com.agentlab.newsdesk.domain.digest;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;

import com.agentlab.newsdesk.domain.digest.Vote.Answer;

import java.util.List;
import java.util.Map;

public record Votes(List<Vote> votes) {

  public static final int PER_ITEM = 3;

  private static final int NEEDED = 2;
  private static final int VOTES_PER_ALLOWED_FAILURE = 10;

  public Votes {
    votes = List.copyOf(votes);
  }

  public boolean tooManyFailed() {
    return failed() * VOTES_PER_ALLOWED_FAILURE > votes.size();
  }

  public long failed() {
    return votes.stream().filter(vote -> vote.answer() == Answer.FAILED).count();
  }

  public Selection selection() {
    return new Selection(
        votes.stream()
            .filter(vote -> vote.answer() == Answer.IN_SCOPE)
            .collect(groupingBy(Vote::item, counting()))
            .entrySet()
            .stream()
            .filter(votesFor -> votesFor.getValue() >= NEEDED)
            .map(Map.Entry::getKey)
            .sorted()
            .toList());
  }
}
