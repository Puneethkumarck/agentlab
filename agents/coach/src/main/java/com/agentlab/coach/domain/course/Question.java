package com.agentlab.coach.domain.course;

import com.agentlab.coach.domain.exceptions.CourseMalformedException;

import lombok.Builder;

import java.util.List;

@Builder(toBuilder = true)
public record Question(String id, String text, List<String> keyPoints, String hint) {

  public Question {
    CourseText.requireId("question", text, id);
    CourseText.require(text, "The question", id, "text");
    CourseText.require(hint, "The question", id, "hint");
    keyPoints = List.copyOf(keyPoints);
    CourseText.requireAny(keyPoints, "The question", id, "key points");
    if (keyPoints.stream().anyMatch(String::isBlank)) {
      throw CourseMalformedException.blankKeyPoint(id);
    }
  }
}
