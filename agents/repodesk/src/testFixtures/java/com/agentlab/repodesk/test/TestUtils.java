package com.agentlab.repodesk.test;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class TestUtils {

  public static Stream<String> stringConstants(Class<?> type) {
    return Arrays.stream(type.getFields())
        .filter(field -> field.getType() == String.class)
        .map(TestUtils::valueOf);
  }

  private static String valueOf(Field constant) {
    try {
      return (String) constant.get(null);
    } catch (IllegalAccessException exception) {
      throw new IllegalStateException(exception);
    }
  }
}
