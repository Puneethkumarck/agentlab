package com.agentlab.coach.domain.turn;

import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.LearnerMessage;

public interface TurnEngine {

  TurnRun reply(HeldSession held, Remembered remembered, LearnerMessage message);
}
