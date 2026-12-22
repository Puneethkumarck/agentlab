package com.agentlab.coach.application.config;

import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.course.CourseProvider;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class CourseConfiguration {

  @Bean
  Course course(CourseProvider provider) {
    return provider.read();
  }
}
