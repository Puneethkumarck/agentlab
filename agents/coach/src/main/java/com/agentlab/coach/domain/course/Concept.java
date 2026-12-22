package com.agentlab.coach.domain.course;

import lombok.Builder;

import java.util.List;

@Builder(toBuilder = true)
public record Concept(
    String id, String title, List<String> needs, String note, List<Question> questions) {

  public Concept {
    CourseText.requireId("concept", title, id);
    CourseText.require(title, "The concept", id, "title");
    CourseText.require(note, "The concept", id, "note");
    needs = List.copyOf(needs);
    questions = List.copyOf(questions);
    CourseText.requireAny(questions, "The concept", id, "questions");
  }
}
