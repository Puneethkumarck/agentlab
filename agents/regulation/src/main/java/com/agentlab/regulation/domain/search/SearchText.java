package com.agentlab.regulation.domain.search;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.List;

public record SearchText(ProvisionAddress address, String text, List<String> pieces) {

  public SearchText {
    pieces = List.copyOf(pieces);
  }

  public static SearchText whole(ProvisionAddress address, String text) {
    return new SearchText(address, text, List.of(text));
  }
}
