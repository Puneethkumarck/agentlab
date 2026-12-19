package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.Question;

public interface Screener {

  ScreeningDecision screen(Question question);
}
