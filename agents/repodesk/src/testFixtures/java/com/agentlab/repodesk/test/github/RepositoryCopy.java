package com.agentlab.repodesk.test.github;

import java.util.Map;

public record RepositoryCopy(
    String repository, String commit, Map<String, byte[]> files, ProjectData project) {}
