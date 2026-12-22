package com.agentlab.coach.application.memory;

import com.agentlab.coach.domain.exceptions.MemoryNotFoundException;
import com.agentlab.coach.domain.memory.Memory;
import com.agentlab.coach.domain.memory.MemoryRepository;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.StudySessionRepository;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemoryHandler {

  private final MemoryRepository memories;
  private final StudySessionRepository sessions;
  private final ReviewRepository reviews;

  public List<Memory> list(Learner learner) {
    return memories.all(learner);
  }

  public void delete(Learner learner, UUID id) {
    if (!memories.delete(learner, id)) {
      throw MemoryNotFoundException.of(id);
    }
  }

  @Transactional
  public void deleteEverything(Learner learner) {
    sessions.deleteAll(learner);
    memories.deleteAll(learner);
    reviews.deleteAll(learner);
  }
}
