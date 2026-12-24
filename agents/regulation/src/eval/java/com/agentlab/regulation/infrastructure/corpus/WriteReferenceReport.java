package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.test.eval.ReferenceCheck;
import com.agentlab.regulation.test.eval.ReferenceReport;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Slf4j
public final class WriteReferenceReport {

  private static final Path EVALS = Path.of("evals");

  private WriteReferenceReport() {}

  public static void main(String[] args) throws IOException {
    var acts = CorpusFolders.reading(Path.of("corpus")).read();
    var checks =
        List.of(
            ReferenceCheck.load(EVALS.resolve("reference-check.yaml")),
            ReferenceCheck.load(EVALS.resolve("reference-check-japan.yaml")));
    var file = EVALS.resolve("reference-report.md");
    Files.writeString(file, new ReferenceReport(acts, checks).asMarkdown());
    log.info("Wrote {}", file.toAbsolutePath());
  }
}
