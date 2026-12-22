package com.agentlab.coach.domain.exceptions;

import java.nio.file.Path;

public class CourseUnreadableException extends InternalException {

  private CourseUnreadableException(String message, Throwable cause) {
    super(message, cause);
  }

  public static CourseUnreadableException at(Path file, Exception cause) {
    return new CourseUnreadableException(
        "Could not read the course file %s".formatted(file), cause);
  }
}
