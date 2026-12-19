package com.agentlab.repodesk.domain.exceptions;

import java.util.List;

public final class PathNotFoundException extends RuntimeException {

  private PathNotFoundException(String message) {
    super(message);
  }

  public static PathNotFoundException of(String path, List<String> similar) {
    return new PathNotFoundException(
        "Nothing on main at "
            + path
            + (similar.isEmpty() ? "" : "; similar paths: " + String.join(", ", similar)));
  }
}
