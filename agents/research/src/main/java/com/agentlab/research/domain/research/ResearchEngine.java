package com.agentlab.research.domain.research;

import com.agentlab.research.domain.question.Question;

public interface ResearchEngine {

  ResearchResult research(Question question);
}
