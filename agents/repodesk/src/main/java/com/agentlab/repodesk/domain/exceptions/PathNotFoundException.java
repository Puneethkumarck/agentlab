package com.agentlab.repodesk.domain.exceptions;

import java.util.List;

public final class PathNotFoundException extends RuntimeException {

  private static final int MAX_SIMILAR = 10;

  private PathNotFoundException(String message) {
    super(message);
  }

  public static PathNotFoundException of(String path, List<String> similar) {
    return new PathNotFoundException(
        "Nothing on main at "
            + path
            + (similar.isEmpty()
                ? ""
                : "; similar paths: "
                    + String.join(
                        ", ", similar.subList(0, Math.min(MAX_SIMILAR, similar.size())))));
  }
}
