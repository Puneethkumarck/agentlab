package com.agentlab.repodesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.project.ProjectItem;
import com.agentlab.repodesk.domain.project.ProjectPage;

import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
public final class ProjectPageFixtures {

  public static ProjectPage comments(String... bodies) {
    return new ProjectPage(
        Arrays.stream(bodies)
            .map(body -> new ProjectItem(new Source("issue #1", "url"), Map.of("body", body)))
            .toList(),
        null,
        null);
  }
}
