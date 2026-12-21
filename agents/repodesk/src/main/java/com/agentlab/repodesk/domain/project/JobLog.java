package com.agentlab.repodesk.domain.project;

import com.agentlab.repodesk.domain.answer.Source;

import org.jspecify.annotations.Nullable;

public record JobLog(Source source, @Nullable String text, int totalLines) {}
