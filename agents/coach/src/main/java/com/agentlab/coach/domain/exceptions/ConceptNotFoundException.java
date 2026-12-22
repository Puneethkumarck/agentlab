package com.agentlab.coach.domain.exceptions;

public class ConceptNotFoundException extends RuntimeException {

  private ConceptNotFoundException(String message) {
    super(message);
  }

  public static ConceptNotFoundException of(String id) {
    return new ConceptNotFoundException("The course has no concept %s".formatted(id));
  }
}
