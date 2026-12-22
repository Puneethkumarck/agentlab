package com.agentlab.coach.domain.turn;

import com.agentlab.coach.domain.episode.Episode;
import com.agentlab.coach.domain.memory.CurrentMemories;

import org.jspecify.annotations.Nullable;

public record Remembered(CurrentMemories memories, @Nullable Episode lastSession) {}
