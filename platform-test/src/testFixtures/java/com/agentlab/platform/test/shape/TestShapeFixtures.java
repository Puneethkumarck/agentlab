package com.agentlab.platform.test.shape;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

@NoArgsConstructor(access = PRIVATE)
public final class TestShapeFixtures {

  public static Path sourceFixture(String name) {
    try {
      return Path.of(
          Objects.requireNonNull(TestShapeFixtures.class.getResource("/testshape/" + name))
              .toURI());
    } catch (URISyntaxException e) {
      throw new IllegalStateException(e);
    }
  }

  public static String sourceFixtureText(String name) {
    try {
      return Files.readString(sourceFixture(name));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
