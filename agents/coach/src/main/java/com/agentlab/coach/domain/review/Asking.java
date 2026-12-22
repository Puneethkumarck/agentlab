package com.agentlab.coach.domain.review;

import com.agentlab.coach.domain.course.Question;

public record Asking(String concept, Question question, int number) {}
