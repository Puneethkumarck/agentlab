package com.agentlab.regulation.domain.answer;

import java.util.List;

public record GivenSoFar(List<String> provisions, List<GivenPiece> pieces, String shown) {

  public GivenSoFar {
    provisions = List.copyOf(provisions);
    pieces = List.copyOf(pieces);
  }

  public record GivenPiece(String provision, int position, int firstStep) {}
}
