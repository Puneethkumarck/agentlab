package com.agentlab.repodesk.domain.project;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record ProjectPage(
    List<ProjectItem> items, @Nullable Integer total, @Nullable String next) {}
