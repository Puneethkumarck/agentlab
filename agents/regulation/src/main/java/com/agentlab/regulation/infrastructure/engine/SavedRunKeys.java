package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.infrastructure.db.run.SavedRun;

import lombok.RequiredArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SavedRunKeys {

  private static final int FORMAT_OF_THE_STATE = 1;

  private final RegulationPrompts prompts;
  private final ModelOptionsFactory options;
  private final ProvisionLookup lookup;

  SavedRun of(String id, Question question) {
    var acts = question.acts().stream().distinct().sorted().collect(Collectors.joining(","));
    return new SavedRun(id, sha256(acts + "\n" + question.text()), versions());
  }

  private String versions() {
    return "%s,%s,corpus@%s,state@%s"
        .formatted(options.modelId(), prompts.versions(), lookup.corpusHash(), FORMAT_OF_THE_STATE);
  }

  private static String sha256(String text) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("Every Java runtime has SHA-256", impossible);
    }
  }
}
