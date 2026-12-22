package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.infrastructure.engine.mapper.ToolMapper;

import lombok.RequiredArgsConstructor;

import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConceptTool {

  private final Course course;
  private final ToolMapper mapper;

  @Tool(
      name = "read_concept",
      description =
          "Reads one concept of the course: its note, which is what you teach from, and the"
              + " concepts a learner needs first. Use it before you explain anything about the"
              + " subject.")
  public ConceptToolResult readConcept(
      @ToolParam(required = false, description = "The concept's ID, as the list of concepts has it")
          @Nullable String concept,
      ToolContext context) {
    var read = course.concept(Objects.requireNonNullElse(concept, ""));
    TurnRunContext.from(context).read(read.id());
    return mapper.toResult(read);
  }
}
