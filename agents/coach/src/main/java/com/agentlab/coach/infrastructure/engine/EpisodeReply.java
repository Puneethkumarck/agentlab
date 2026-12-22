package com.agentlab.coach.infrastructure.engine;

import java.util.List;

record EpisodeReply(List<String> concepts, String hard, String nextStep) {}
