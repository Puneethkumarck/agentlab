package com.agentlab.regulation.domain.corpus;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RequiredArgsConstructor
class PartPacker {

  private final int maxChars;
  private final List<ProvisionPart> full = new ArrayList<>();
  private final List<ProvisionAddress> holds = new ArrayList<>();
  private final Set<PieceId> pieces = new HashSet<>();
  private String text = "";

  boolean fits(String whole) {
    return whole.length() <= maxChars;
  }

  void add(String piece, Set<PieceId> ids, List<ProvisionAddress> whole) {
    if (!pieces.isEmpty() && !fits(text + "\n" + piece)) {
      close();
    }
    text = pieces.isEmpty() ? piece : text + "\n" + piece;
    pieces.addAll(ids);
    holds.addAll(whole);
  }

  List<ProvisionPart> parts() {
    close();
    return List.copyOf(full);
  }

  private void close() {
    full.add(new ProvisionPart(text, holds, pieces));
    text = "";
    holds.clear();
    pieces.clear();
  }
}
