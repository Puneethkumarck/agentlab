package com.agentlab.newsdesk.infrastructure.corpus;

import static java.time.ZoneOffset.UTC;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.exceptions.CorpusUnreadableException;
import com.agentlab.newsdesk.domain.newsday.Capture;
import com.agentlab.newsdesk.domain.newsday.CapturedFeed;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class CorpusReader {

  private static final DateTimeFormatter TAKEN_AT =
      DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HHmm").withResolverStyle(ResolverStyle.STRICT);

  private final CorpusProperties properties;
  private final FeedParser parser;

  List<Capture> capturesUpTo(Instant time) {
    return folders().stream()
        .filter(folder -> !folder.takenAt().isAfter(time))
        .map(folder -> new Capture(folder.takenAt(), feeds(folder.path())))
        .toList();
  }

  boolean hasCaptureAfter(Instant time) {
    return folders().stream().anyMatch(folder -> folder.takenAt().isAfter(time));
  }

  private List<CaptureFolder> folders() {
    var captures = properties.directory().resolve("captures");
    try (var entries = Files.list(captures)) {
      return entries
          .filter(Files::isDirectory)
          .sorted()
          .flatMap(path -> takenAt(path).map(takenAt -> new CaptureFolder(path, takenAt)).stream())
          .toList();
    } catch (IOException failure) {
      throw CorpusUnreadableException.at(captures, failure);
    }
  }

  private static Optional<Instant> takenAt(Path folder) {
    try {
      return Optional.of(
          LocalDateTime.parse(folder.getFileName().toString(), TAKEN_AT).toInstant(UTC));
    } catch (DateTimeParseException notCapture) {
      log.debug("Ignoring folder that is not a capture folder={}", folder);
      return Optional.empty();
    }
  }

  private List<CapturedFeed> feeds(Path folder) {
    return manifest(folder.resolve("manifest.txt")).stream()
        .map(entry -> feed(folder, entry))
        .toList();
  }

  private static List<ManifestEntry> manifest(Path manifest) {
    var lines = lines(manifest);
    if (lines.isEmpty()) {
      throw CorpusUnreadableException.emptyManifest(manifest);
    }
    return IntStream.range(0, lines.size())
        .mapToObj(index ->
            ManifestEntry.parse(lines.get(index))
                .orElseThrow(
                    () -> CorpusUnreadableException.malformedManifest(manifest, index + 1)))
        .toList();
  }

  private static List<String> lines(Path file) {
    try {
      return Files.readAllLines(file);
    } catch (IOException failure) {
      throw CorpusUnreadableException.at(file, failure);
    }
  }

  private CapturedFeed feed(Path folder, ManifestEntry entry) {
    if (!entry.isFetched()) {
      return new CapturedFeed(entry.feed(), List.of());
    }
    var file = folder.resolve(entry.fileName());
    try (var body = Files.newInputStream(file)) {
      return new CapturedFeed(entry.feed(), parser.parse(body));
    } catch (IOException failure) {
      throw CorpusUnreadableException.at(file, failure);
    }
  }

  private record CaptureFolder(Path path, Instant takenAt) {}
}
