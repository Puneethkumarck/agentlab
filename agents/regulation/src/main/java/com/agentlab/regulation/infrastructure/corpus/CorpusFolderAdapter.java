package com.agentlab.regulation.infrastructure.corpus;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.agentlab.regulation.application.config.CorpusProperties;
import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActStructure;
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
  private final EuActParser parser;
  private final EuDivisionParser divisionParser;
  private final ManifestMapper mapper;

  @Override
  public String hash() {
    manifest().acts().forEach(this::unchangedBytes);
    var digest = sha256();
    digest.update("parser %d\n".formatted(EuActParser.VERSION).getBytes(UTF_8));
    digest.update(bytes(properties.directory().resolve(MANIFEST)));
    return HexFormat.of().formatHex(digest.digest());
  }

  @Override
  public List<Act> read() {
    var acts = manifest().acts().stream().map(this::act).toList();
    var reader = new ReferenceReader(acts);
    return acts.stream().map(act -> withReferences(act, reader)).toList();
  }

  private Act act(Manifest.Entry entry) {
    var xhtml = new String(unchangedBytes(entry), UTF_8);
    var provisions = parser.parse(entry.key(), xhtml);
    var structure =
        new ActStructure(
            divisionParser.parse(entry.key(), xhtml), List.of(), DefinedTerms.in(provisions));
    return new Act(mapper.toDetails(entry), provisions, structure);
  }

  private static Act withReferences(Act act, ReferenceReader reader) {
    var structure = act.structure();
    return new Act(
        act.details(),
        act.provisions(),
        new ActStructure(structure.divisions(), reader.read(act), structure.terms()));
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
    var file = properties.directory().resolve(entry.file());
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
