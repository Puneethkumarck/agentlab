package com.agentlab.coach.domain.course;

import lombok.Builder;

import java.util.List;

@Builder(toBuilder = true)
public record Question(String id, String text, List<String> keyPoints, String hint) {

  public Question {
    CourseText.requireId(id);
    CourseText.require(text, "The question", id, "text");
    CourseText.require(hint, "The question", id, "hint");
    keyPoints = List.copyOf(keyPoints);
    CourseText.requireAny(keyPoints, "The question", id, "key points");
    keyPoints.forEach(keyPoint -> CourseText.require(keyPoint, "The question", id, "key point"));
  }
}
