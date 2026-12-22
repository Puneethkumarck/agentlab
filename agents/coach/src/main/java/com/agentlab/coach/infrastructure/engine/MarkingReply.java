package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.domain.review.KeyPointMark;

import java.util.List;

record MarkingReply(List<KeyPointMark> marks) {}
