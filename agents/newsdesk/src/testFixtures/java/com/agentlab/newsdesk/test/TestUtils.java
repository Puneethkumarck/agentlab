package com.agentlab.newsdesk.test;

import static lombok.AccessLevel.PRIVATE;
import static org.assertj.core.api.Assertions.assertThat;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.trace.data.SpanData;
import lombok.NoArgsConstructor;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class TestUtils {

  public static SpanData only(List<SpanData> spans, String name) {
    var matching = spans.stream().filter(span -> span.getName().equals(name)).toList();
    assertThat(matching).as("spans named %s", name).hasSize(1);
    return matching.getFirst();
  }

  public static @Nullable String attribute(SpanData span, String name) {
    return span.getAttributes().get(AttributeKey.stringKey(name));
  }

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

  public static List<String> ancestors(List<SpanData> spans, SpanData span) {
    var parents =
        spans.stream().collect(Collectors.toMap(SpanData::getSpanId, SpanData::getParentSpanId));
    return Stream.iterate(span.getParentSpanId(), parents::containsKey, parents::get).toList();
  }
}
