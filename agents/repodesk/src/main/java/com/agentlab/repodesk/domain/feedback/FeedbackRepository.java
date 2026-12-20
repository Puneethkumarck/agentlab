package com.agentlab.repodesk.domain.feedback;

import com.agentlab.repodesk.domain.channel.Reaction;

import java.util.List;

public interface FeedbackRepository {

  boolean save(Reaction reaction, Thumb thumb);

  boolean remove(Reaction reaction, Thumb thumb);

  int count(Thumb thumb);

  List<Downvoted> downvoted();
}
