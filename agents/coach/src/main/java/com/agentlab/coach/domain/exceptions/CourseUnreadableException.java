package com.agentlab.coach.domain.exceptions;

import java.nio.file.Path;

public class CourseUnreadableException extends InternalException {

  private CourseUnreadableException(String message, Throwable cause) {
    super(message, cause);
  }

  public static CourseUnreadableException at(Path file, int line, String reason, Exception cause) {
    return new CourseUnreadableException(
        "Could not read the course file %s, line %d: %s".formatted(file, line, reason), cause);
  }

  public static CourseUnreadableException at(Path file, Exception cause) {
    return new CourseUnreadableException(
        "Could not read the course file %s".formatted(file), cause);
  }
}
