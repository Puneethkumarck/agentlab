package com.agentlab.platform.checkpoint;

public final class KeyHeldException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private KeyHeldException(String message) {
    super(message);
  }

  static KeyHeldException of(CheckpointKey key) {
    return new KeyHeldException(
        "Another run of %s holds request %s".formatted(key.agent(), key.request()));
  }
}
