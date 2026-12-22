package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.domain.episode.EpisodeRepository;
import com.agentlab.coach.domain.episode.RecallQuery;
import com.agentlab.coach.domain.episode.TextEmbedder;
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
public class RecallTool {

  private final EpisodeRepository episodes;
  private final TextEmbedder embedder;
  private final ToolMapper mapper;

  @Tool(
      name = "recall_sessions",
      description =
          "Finds earlier, closed sessions of this learner by what they were about: for each the"
              + " date, the concepts, what was hard and what was to come next, the best match first."
              + " Use it when the learner refers to an earlier session, or when it helps to know what"
              + " was hard for them. It always gives the nearest sessions, also when none fits. It"
              + " knows nothing of this session and nothing about the subject.")
  public RecallToolResult recallSessions(
      @ToolParam(
              required = false,
              description = "What to look for, in a few words, such as: limits of an agent run")
          @Nullable String query,
      ToolContext context) {
    var learner = TurnRunContext.from(context).learner();
    var recall = new RecallQuery(Objects.requireNonNullElse(query, ""));
    return mapper.toResult(episodes.recall(learner, recall, embedder.embedQuery(recall)));
  }
}
