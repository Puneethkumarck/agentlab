package com.agentlab.coach.domain.exceptions;

import java.util.List;

public class CourseMalformedException extends InternalException {

  private CourseMalformedException(String message) {
    super(message);
  }

  public static CourseMalformedException withoutTitle() {
    return new CourseMalformedException("The course has no title");
  }

  public static CourseMalformedException withoutConcepts() {
    return new CourseMalformedException("The course has no concepts");
  }

  public static CourseMalformedException without(String owner, String id, String field) {
    return new CourseMalformedException("%s %s has no %s".formatted(owner, id, field));
  }

  public static CourseMalformedException blankKeyPoint(String question) {
    return new CourseMalformedException(
        "The question %s has a blank key point".formatted(question));
  }

  public static CourseMalformedException badId(String kind, String name, String id) {
    return new CourseMalformedException(
        "The %s '%s' has the ID '%s': an ID is lower-case letters and digits, with single hyphens between them"
            .formatted(kind, name, id));
  }

  public static CourseMalformedException repeatedId(String kind, String id) {
    return new CourseMalformedException("Two %s have the ID %s".formatted(kind, id));
  }

  public static CourseMalformedException unknownNeed(String concept, String need) {
    return new CourseMalformedException(
        "The concept %s needs %s, which the course does not have".formatted(concept, need));
  }

  public static CourseMalformedException circle(List<String> path) {
    return new CourseMalformedException(
        "Concepts need each other in a circle: %s".formatted(String.join(" -> ", path)));
  }
}
