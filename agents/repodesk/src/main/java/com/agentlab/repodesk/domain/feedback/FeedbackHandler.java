package com.agentlab.repodesk.domain.feedback;

import com.agentlab.repodesk.domain.channel.Reaction;
import com.agentlab.repodesk.domain.channel.SlackChannel;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FeedbackHandler {

  private final FeedbackRepository feedback;
  private final SlackChannel slack;

  public void add(Reaction reaction) {
    Thumb.of(reaction.emoji())
        .filter(thumb -> feedback.save(reaction, thumb))
        .ifPresent(thumb -> logged("added", reaction, thumb));
  }

  public void remove(Reaction reaction) {
    Thumb.of(reaction.emoji())
        .filter(thumb -> feedback.remove(reaction, thumb))
        .ifPresent(thumb -> logged("removed", reaction, thumb));
  }

  public Map<Disliked, String> dislikedWithLinks() {
    var links = new LinkedHashMap<Disliked, String>();
    for (var answer : feedback.disliked()) {
      links.put(answer, slack.link(answer.channel(), answer.thread(), answer.reply()));
    }
    return links;
  }

  private static void logged(String change, Reaction reaction, Thumb thumb) {
    log.info(
        "Feedback {} channel={} reply={} thumb={}",
        change,
        reaction.channel(),
        reaction.message(),
        thumb);
  }
}
