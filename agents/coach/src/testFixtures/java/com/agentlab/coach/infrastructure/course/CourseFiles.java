package com.agentlab.coach.infrastructure.course;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.application.config.CourseProperties;
import com.agentlab.coach.domain.course.Course;

import lombok.NoArgsConstructor;

import java.nio.file.Path;

import org.mapstruct.factory.Mappers;

@NoArgsConstructor(access = PRIVATE)
public final class CourseFiles {

  public static Course read(Path file) {
    return new CourseFileAdapter(
            new CourseProperties(file), Mappers.getMapper(CourseFileMapper.class))
        .read();
  }
}
