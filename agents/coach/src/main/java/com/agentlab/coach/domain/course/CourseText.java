package com.agentlab.coach.domain.course;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.exceptions.CourseMalformedException;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.regex.Pattern;

@NoArgsConstructor(access = PRIVATE)
final class CourseText {

  private static final Pattern ID = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

  static void requireId(String kind, String name, String id) {
    if (!ID.matcher(id).matches()) {
      throw CourseMalformedException.badId(kind, name, id);
    }
  }

  static void require(String text, String owner, String id, String field) {
    if (text.isBlank()) {
      throw CourseMalformedException.without(owner, id, field);
    }
  }

  static void requireAny(List<?> values, String owner, String id, String field) {
    if (values.isEmpty()) {
      throw CourseMalformedException.without(owner, id, field);
    }
  }
}
