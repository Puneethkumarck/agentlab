package com.agentlab.newsdesk.infrastructure.corpus;

import static java.time.ZoneOffset.UTC;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.exceptions.CorpusUnreadableException;
import com.agentlab.newsdesk.domain.newsday.Capture;
import com.agentlab.newsdesk.domain.newsday.CapturedFeed;

import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CorpusReader {

  private static final Pattern CAPTURE_FOLDER = Pattern.compile("\\d{4}-\\d{2}-\\d{2}T\\d{4}");
  private static final DateTimeFormatter TAKEN_AT =
      DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HHmm");

  private final CorpusProperties properties;
  private final FeedParser parser;

  List<Capture> captures() {
    return captureFolders(properties.directory().resolve("captures")).stream()
        .map(this::capture)
        .toList();
  }

  private static List<Path> captureFolders(Path captures) {
    try (var entries = Files.list(captures)) {
      return entries
          .filter(entry -> CAPTURE_FOLDER.matcher(entry.getFileName().toString()).matches())
          .filter(Files::isDirectory)
          .sorted()
          .toList();
    } catch (IOException failure) {
      throw CorpusUnreadableException.at(captures, failure);
    }
  }

  private Capture capture(Path folder) {
    var feeds =
        manifest(folder.resolve("manifest.txt")).stream()
            .filter(ManifestEntry::isFetched)
            .map(entry -> feed(folder, entry))
            .toList();
    return new Capture(takenAt(folder), feeds);
  }

  private static Instant takenAt(Path folder) {
    return LocalDateTime.parse(folder.getFileName().toString(), TAKEN_AT).toInstant(UTC);
  }

  private static List<ManifestEntry> manifest(Path manifest) {
    var lines = lines(manifest);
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
    var file = folder.resolve(entry.fileName());
    try (var body = Files.newInputStream(file)) {
      return new CapturedFeed(entry.feed(), parser.parse(body));
    } catch (IOException failure) {
      throw CorpusUnreadableException.at(file, failure);
    }
  }
}
