package com.agentlab.regulation.infrastructure.corpus;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;
import com.agentlab.regulation.domain.corpus.ActStructure;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
class UsActReader implements ActReader {

  private static final int VERSION = 1;

  @Override
  public ActFormat format() {
    return ActFormat.US_PUBLIC_LAW;
  }

  @Override
  public int version() {
    return VERSION;
  }

  @Override
  public Act read(ActDetails details, byte[] file) {
    var parsed = new UsActParser(details.key()).parse(new String(file, UTF_8));
    var references = new UsReferenceReader(details.shortName(), parsed).read();
    return new Act(
        details,
        parsed.stream().map(UsProvision::provision).toList(),
        new ActStructure(
            List.of(), references, parsed.stream().flatMap(UsProvision::terms).toList()));
  }
}
