package com.agentlab.repodesk.test.frozen;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

import com.agentlab.repodesk.test.github.ProjectData;
import com.agentlab.repodesk.test.github.RepositoryCopy;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public record FrozenCopy(RepositoryCopy copy, Instant takenAt) {

  public static final Path EVALS = Path.of("evals");

  private static final String ARCHIVE = "frozen-copy/copy.zip";
  private static final String ABOUT = "frozen-copy/copy.json";
  private static final String INVENTED = "invented-issues.json";
  private static final String FILES = "repository/";
  private static final String PROJECT = "project.json";
  private static final JsonMapper JSON =
      JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

  public record About(
      String repository,
      String commit,
      Instant takenAt,
      int files,
      int issues,
      int pullRequests,
      int runs,
      int jobs,
      int logs) {}

  private record InventedIssue(boolean invented, String why, Map<String, Object> issue) {}

  public static FrozenCopy load(Path evals) {
    try {
      var about = JSON.readValue(Files.readString(evals.resolve(ABOUT)), About.class);
      var files = new TreeMap<>(unzipped(Files.readAllBytes(evals.resolve(ARCHIVE))));
      var project = JSON.readValue(files.remove(PROJECT), ProjectData.class);
      var paths = new TreeMap<String, byte[]>();
      files.forEach((name, bytes) -> paths.put(name.substring(FILES.length()), bytes));
      return new FrozenCopy(
          new RepositoryCopy(about.repository(), about.commit(), paths, project), about.takenAt());
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }

  public RepositoryCopy withInventedIssues(Path evals) {
    try {
      var invented =
          JSON.readValue(
              Files.readString(evals.resolve(INVENTED)),
              new TypeReference<List<InventedIssue>>() {});
      var issues = new ArrayList<>(copy.project().issues());
      invented.forEach(one -> issues.add(one.issue()));
      return new RepositoryCopy(
          copy.repository(), copy.commit(), copy.files(), copy.project().withIssues(issues));
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }

  public About about() {
    var project = copy.project();
    return new About(
        copy.repository(),
        copy.commit(),
        takenAt,
        copy.files().size(),
        project.issues().size(),
        project.pullRequests().size(),
        project.runs().size(),
        project.jobs().values().stream().mapToInt(List::size).sum(),
        project.logs().size());
  }

  void save(Path evals) {
    try {
      var archive = evals.resolve(ARCHIVE);
      var written = archive.resolveSibling("copy.zip.tmp");
      Files.createDirectories(archive.getParent());
      try (var zip = new ZipOutputStream(Files.newOutputStream(written))) {
        add(zip, PROJECT, JSON.writeValueAsBytes(copy.project()));
        for (var file : new TreeMap<>(copy.files()).entrySet()) {
          add(zip, FILES + file.getKey(), file.getValue());
        }
      }
      Files.move(written, archive, REPLACE_EXISTING);
      Files.write(evals.resolve(ABOUT), (JSON.writeValueAsString(about()) + "\n").getBytes(UTF_8));
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }

  static Map<String, byte[]> unzipped(byte[] archive) throws IOException {
    var files = new TreeMap<String, byte[]>();
    try (var zip = new ZipInputStream(new ByteArrayInputStream(archive))) {
      for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
        if (!entry.isDirectory()) {
          files.put(entry.getName(), zip.readAllBytes());
        }
      }
    }
    return files;
  }

  private void add(ZipOutputStream zip, String name, byte[] bytes) throws IOException {
    var entry = new ZipEntry(name);
    entry.setTimeLocal(LocalDateTime.ofInstant(takenAt, ZoneOffset.UTC));
    zip.putNextEntry(entry);
    zip.write(bytes);
    zip.closeEntry();
  }
}
