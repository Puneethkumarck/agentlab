package com.agentlab.repodesk.domain.feedback;

import com.agentlab.repodesk.domain.channel.Reaction;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FeedbackHandler {

  private final FeedbackRepository feedback;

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

  private static void logged(String change, Reaction reaction, Thumb thumb) {
    log.info(
        "Feedback {} channel={} reply={} thumb={}",
        change,
        reaction.channel(),
        reaction.message(),
        thumb);
  }
}
