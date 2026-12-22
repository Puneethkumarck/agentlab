package com.agentlab.newsdesk.infrastructure.corpus;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;

class FixtureManifestsTest {

  private static final Path CAPTURES = Path.of("fixture-days/captures");

  @Test
  void shouldDescribeTheCapturedFilesAsTheyAre() throws Exception {
    // given
    var written = new ArrayList<String>();
    var actual = new ArrayList<String>();

    // when
    try (var manifests = Files.newDirectoryStream(CAPTURES, "*")) {
      for (var capture : manifests) {
        for (var line : Files.readAllLines(capture.resolve("manifest.txt"))) {
          var columns = line.split(" ");
          var file = capture.resolve(columns[3] + ".xml");
          if (columns.length == 6 && Files.exists(file)) {
            var bytes = Files.readAllBytes(file);
            var hash = MessageDigest.getInstance("SHA-256").digest(bytes);
            written.add(file + " " + columns[2] + " " + columns[5]);
            actual.add(file + " " + bytes.length + " " + HexFormat.of().formatHex(hash));
          }
        }
      }
    }

    // then
    assertThat(written).isNotEmpty().isEqualTo(actual);
  }
}
