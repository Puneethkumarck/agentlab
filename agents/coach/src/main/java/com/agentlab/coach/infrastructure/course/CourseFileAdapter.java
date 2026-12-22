package com.agentlab.coach.infrastructure.course;

import com.agentlab.coach.application.config.CourseProperties;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.course.CourseProvider;
import com.agentlab.coach.domain.exceptions.CourseUnreadableException;

import com.fasterxml.jackson.annotation.Nulls;
import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CourseFileAdapter implements CourseProvider {

  private static final YAMLMapper YAML =
      YAMLMapper.builder()
          .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
          .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
          .changeDefaultNullHandling(nulls -> nulls.withContentNulls(Nulls.FAIL))
          .build();

  private final CourseProperties properties;
  private final CourseFileMapper mapper;

  @Override
  public Course read() {
    return mapper.toDomain(file());
  }

  private CourseFile file() {
    var path = properties.file();
    try {
      return YAML.readValue(Files.readString(path), CourseFile.class);
    } catch (JacksonException malformed) {
      var line = malformed.getLocation() == null ? 0 : malformed.getLocation().getLineNr();
      throw CourseUnreadableException.at(path, line, malformed.getOriginalMessage(), malformed);
    } catch (IOException unreadable) {
      throw CourseUnreadableException.at(path, unreadable);
    }
  }
}
