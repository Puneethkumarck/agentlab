package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;

import org.springframework.stereotype.Component;

@Component
class JapaneseActReader implements ActReader {

  private static final int VERSION = 2;

  @Override
  public ActFormat format() {
    return ActFormat.JAPANESE_ACT_IN_ENGLISH;
  }

  @Override
  public int version() {
    return VERSION;
  }

  @Override
  public Act read(ActDetails details, byte[] file) {
    var parsed = new JapaneseActParser(details).parse(WordFile.blocksOf(details.key(), file));
    return new JapaneseReferenceReader(parsed).withReferencesAndTerms();
  }
}
