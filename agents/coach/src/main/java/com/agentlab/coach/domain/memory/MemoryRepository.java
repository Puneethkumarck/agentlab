package com.agentlab.coach.domain.memory;

import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.Turn;

import java.util.List;
import java.util.UUID;

public interface MemoryRepository {

  List<Memory> all(Learner learner);

  void add(StudySession session, Turn turn, List<NewMemory> memories);

  boolean delete(Learner learner, UUID id);

  void deleteAll(Learner learner);
}
