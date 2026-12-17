package com.agentlab.platform.guard;

import java.util.Optional;

public interface Guard {

  String name();

  Optional<String> check(String text);
}
