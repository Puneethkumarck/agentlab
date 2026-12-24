package com.agentlab.regulation.evals;

import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.regulation.RegulationApplication;
import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.test.config.TestProperties;
import com.agentlab.regulation.test.eval.AnswerKey;
import com.agentlab.regulation.test.eval.RetrievalReport;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.springframework.boot.builder.SpringApplicationBuilder;

@Slf4j
public final class WriteRetrievalReport {

  private static final Path EVALS = Path.of("evals");
  private static final int BOTH_LISTS_WHOLE = 2 * SearchQuery.DEFAULT_LIMIT;

  private WriteRetrievalReport() {}

  public static void main(String[] args) throws IOException {
    var dataset = EvalDatasets.load(EVALS.resolve("questions.yaml"));
    var key = AnswerKey.load(EVALS.resolve("must-cite.yaml"));
    try (var postgres = SharedPostgres.forThisProgram();
        var context =
            new SpringApplicationBuilder(RegulationApplication.class)
                .run(
                    postgres.arguments(
                        "--server.port=0",
                        "--management.otlp.metrics.export.enabled=false",
                        "--" + TestProperties.COMMITTED_ACTS_ONLY,
                        "--regulation.corpus.directory=corpus"))) {
      var handler = context.getBean(ProvisionLookup.class);
      var report =
          RetrievalReport.of(
              dataset,
              key,
              question -> handler.search(new SearchQuery(question, List.of(), BOTH_LISTS_WHOLE)));
      var file = EVALS.resolve("retrieval-report.md");
      Files.writeString(file, report.asMarkdown());
      log.info("Wrote {}", file.toAbsolutePath());
    }
  }
}
