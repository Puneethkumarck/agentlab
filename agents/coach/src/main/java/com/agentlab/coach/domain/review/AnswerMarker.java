package com.agentlab.coach.domain.review;

import com.agentlab.coach.domain.course.Question;

@FunctionalInterface
public interface AnswerMarker {

  MarkingRun mark(Question question, String answer);
}
