package com.agentlab.regulation.infrastructure.corpus;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.util.Comparator.comparing;

import com.agentlab.regulation.application.config.CorpusProperties;
import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;
import com.agentlab.regulation.domain.corpus.CorpusFiles;
import com.agentlab.regulation.domain.exceptions.CorpusUnreadableException;

import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CorpusFolderAdapter implements CorpusFiles {

  private static final String MANIFEST = "manifest.json";
  private static final JsonMapper JSON =
      JsonMapper.builder()
          .enable(
              DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES,
              DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
          .build();

  private final CorpusProperties properties;
  private final List<ActReader> readers;
  private final ManifestMapper mapper;

  @Override
  public String hash() {
    var present = present();
    present.forEach(this::unchangedBytes);
    var digest = sha256();
    readers.stream()
        .sorted(comparing(ActReader::format))
        .map(reader -> "parser %s %d\n".formatted(reader.format(), reader.version()))
        .forEach(line -> digest.update(line.getBytes(UTF_8)));
    digest.update(bytes(properties.directory().resolve(MANIFEST)));
    present.stream()
        .filter(Manifest.Entry::local)
        .map(entry -> "local act %s\n".formatted(entry.key()))
        .forEach(line -> digest.update(line.getBytes(UTF_8)));
    return HexFormat.of().formatHex(digest.digest());
  }

  @Override
  public List<Act> read() {
    var acts = present().stream().map(this::act).toList();
    return acts.stream()
        .map(act -> readerOf(act.details().format()).withReferencesInto(acts, act))
        .toList();
  }

  @Override
  public List<ActDetails> localActs() {
    return manifest().acts().stream().filter(Manifest.Entry::local).map(mapper::toDetails).toList();
  }

  private List<Manifest.Entry> present() {
    return manifest().acts().stream()
        .filter(entry -> !entry.local() || !Files.notExists(fileOf(entry), NOFOLLOW_LINKS))
        .toList();
  }

  private Path fileOf(Manifest.Entry entry) {
    var folder = entry.local() ? properties.localDirectory() : properties.directory();
    return folder.resolve(entry.file());
  }

  private Act act(Manifest.Entry entry) {
    return readerOf(entry.format()).read(mapper.toDetails(entry), unchangedBytes(entry));
  }

  private ActReader readerOf(ActFormat format) {
    return readers.stream().filter(reader -> reader.format() == format).findFirst().orElseThrow();
  }

  private Manifest manifest() {
    var file = properties.directory().resolve(MANIFEST);
    try {
      return JSON.readValue(bytes(file), Manifest.class);
    } catch (JacksonException malformed) {
      throw CorpusUnreadableException.at(file, malformed);
    }
  }

  private byte[] unchangedBytes(Manifest.Entry entry) {
    var file = fileOf(entry);
    var bytes = bytes(file);
    if (!HexFormat.of().formatHex(sha256().digest(bytes)).equals(entry.sha256())) {
      throw CorpusUnreadableException.changed(file);
    }
    return bytes;
  }

  private static byte[] bytes(Path file) {
    try {
      return Files.readAllBytes(file);
    } catch (IOException failure) {
      throw CorpusUnreadableException.at(file, failure);
    }
  }

  private static MessageDigest sha256() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }
}
