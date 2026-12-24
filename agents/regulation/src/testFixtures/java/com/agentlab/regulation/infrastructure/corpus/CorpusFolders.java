package com.agentlab.regulation.infrastructure.corpus;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.application.config.CorpusProperties;

import lombok.NoArgsConstructor;

import java.nio.file.Path;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
final class CorpusFolders {

  static CorpusFolderAdapter reading(Path folder) {
    return new CorpusFolderAdapter(
        new CorpusProperties(folder),
        List.of(
            new EuActReader(new EuActParser(), new EuDivisionParser()),
            new UsActReader(),
            new JapaneseActReader()),
        new ManifestMapperImpl());
  }
}
