package com.agentlab.regulation.infrastructure.corpus;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.application.config.CorpusProperties;

import lombok.NoArgsConstructor;

import java.nio.file.Path;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
final class CorpusFolders {

  private static final Path NO_LOCAL_ACTS = Path.of("build/no-local-acts");

  static CorpusFolderAdapter reading(Path folder) {
    return reading(folder, NO_LOCAL_ACTS);
  }

  static CorpusFolderAdapter reading(Path folder, Path local) {
    return new CorpusFolderAdapter(
        new CorpusProperties(folder, local),
        List.of(
            new EuActReader(new EuActParser(), new EuDivisionParser()),
            new UsActReader(),
            new JapaneseActReader()),
        new ManifestMapperImpl());
  }
}
