package com.agentlab.coach.domain.session;

import com.agentlab.platform.run.RunId;

public record HeldSession(StudySession session, RunId runId, long version) {}
