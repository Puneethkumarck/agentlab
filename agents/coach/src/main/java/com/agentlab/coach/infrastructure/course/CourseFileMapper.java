package com.agentlab.coach.infrastructure.course;

import com.agentlab.coach.domain.course.Course;

import org.mapstruct.Mapper;

@Mapper
interface CourseFileMapper {

  Course toDomain(CourseFile file);
}
