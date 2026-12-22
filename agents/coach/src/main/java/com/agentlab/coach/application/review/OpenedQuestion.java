package com.agentlab.coach.application.review;

import com.agentlab.coach.domain.course.Question;

import java.util.UUID;

public record OpenedQuestion(Question question, int asking, UUID askingId) {}
