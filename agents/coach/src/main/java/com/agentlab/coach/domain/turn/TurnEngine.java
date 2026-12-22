package com.agentlab.coach.domain.turn;

import com.agentlab.coach.domain.memory.CurrentMemories;
import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.LearnerMessage;

public interface TurnEngine {

  TurnRun reply(HeldSession held, CurrentMemories memories, LearnerMessage message);
}
