package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.test.eval.ReferenceCheck;
import com.agentlab.regulation.test.eval.ReferenceReport;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
public final class WriteReferenceReport {

  private static final Path EVALS = Path.of("evals");

  private WriteReferenceReport() {}

  public static void main(String[] args) throws IOException {
    var acts = CorpusFolders.reading(Path.of("corpus")).read();
    var check = ReferenceCheck.load(EVALS.resolve("reference-check.yaml"));
    var file = EVALS.resolve("reference-report.md");
    Files.writeString(file, new ReferenceReport(acts, check).asMarkdown());
    log.info("Wrote {}", file.toAbsolutePath());
  }
}
