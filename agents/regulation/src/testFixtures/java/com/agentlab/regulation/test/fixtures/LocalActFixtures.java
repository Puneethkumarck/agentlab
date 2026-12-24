package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.api.model.ActResponse;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;

import lombok.NoArgsConstructor;
import lombok.SneakyThrows;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class LocalActFixtures {

  private static final Path SAME_TEXT = Path.of("src/testFixtures/two-acts/bell.xhtml");

  public static ActDetails chime() {
    return ActDetails.builder()
        .key("chime")
        .shortName("Chime Charter")
        .title("Charter on wind chimes, made up for tests")
        .identifier("TEST-CHIME")
        .version(LocalDate.parse("2026-01-31"))
        .origin(URI.create("https://example.org/chime"))
        .licence("Made up for tests, personal copy only")
        .jurisdiction("Chime Harbour")
        .notice("The chime text is made up for tests and may not be passed on.")
        .missingAmendments(List.of())
        .format(ActFormat.CONSOLIDATED_EU_ACT)
        .build();
  }

  public static ActResponse chimeHeld() {
    return new ActResponse(
        "chime",
        "Chime Charter",
        "Charter on wind chimes, made up for tests",
        "TEST-CHIME",
        LocalDate.parse("2026-01-31"),
        URI.create("https://example.org/chime"),
        "Made up for tests, personal copy only",
        1,
        "Chime Harbour",
        "The chime text is made up for tests and may not be passed on.",
        List.of(),
        true);
  }

  @SneakyThrows
  public static Path putChimeInto(Path localFolder) {
    Files.createDirectories(localFolder);
    return Files.copy(SAME_TEXT, localFolder.resolve("chime.xhtml"));
  }

  public static String localFolder(Path folder) {
    return "--regulation.corpus.local-directory=" + folder;
  }
}
