package com.agentlab.repodesk.domain.repository;

import java.util.List;

public record CodeMatch(String repository, String path, List<String> fragments) {}
