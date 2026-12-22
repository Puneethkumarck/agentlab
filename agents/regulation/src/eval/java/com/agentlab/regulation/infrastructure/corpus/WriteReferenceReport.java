package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.application.config.CorpusProperties;
import com.agentlab.regulation.test.eval.ReferenceCheck;
import com.agentlab.regulation.test.eval.ReferenceReport;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.mapstruct.factory.Mappers;

@Slf4j
public final class WriteReferenceReport {

  private static final Path EVALS = Path.of("evals");

  private WriteReferenceReport() {}

  public static void main(String[] args) throws IOException {
    var acts =
        new CorpusFolderAdapter(
                new CorpusProperties(Path.of("corpus")),
                new EuActParser(),
                new EuDivisionParser(),
                Mappers.getMapper(ManifestMapper.class))
            .read();
    var check = ReferenceCheck.load(EVALS.resolve("reference-check.yaml"));
    var file = EVALS.resolve("reference-report.md");
    Files.writeString(file, new ReferenceReport(acts, check).asMarkdown());
    log.info("Wrote {}", file.toAbsolutePath());
  }
}
