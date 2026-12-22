package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.review.ReviewPlan;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.coach.infrastructure.engine.mapper.ToolMapper;

import lombok.RequiredArgsConstructor;

import java.time.Clock;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProgressTool {

  private final Course course;
  private final ReviewRepository reviews;
  private final Clock clock;
  private final ToolMapper mapper;

  @Tool(
      name = "show_progress",
      description =
          "Shows how far this learner is: for each concept its state, its mastery in percent, the"
              + " concepts it waits for and how many of its questions are due. It is worked out from"
              + " the questions they answered. Use it when they ask how they are doing or what to"
              + " study next, or say that they know something already. Do not use it to explain the"
              + " subject.")
  public ProgressToolResult showProgress(ToolContext context) {
    var learner = TurnRunContext.from(context).learner();
    return mapper.toResult(new ReviewPlan(course, reviews.all(learner)).progress(clock.instant()));
  }
}
