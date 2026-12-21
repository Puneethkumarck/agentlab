package com.agentlab.repodesk.domain.project;

import com.agentlab.repodesk.domain.answer.Source;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record JobLogs(@Nullable Source run, List<JobLog> logs) {}
