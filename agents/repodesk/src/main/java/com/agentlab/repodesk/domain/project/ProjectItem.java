package com.agentlab.repodesk.domain.project;

import com.agentlab.repodesk.domain.answer.Source;

import java.util.Map;

public record ProjectItem(Source source, Map<String, Object> facts) {}
