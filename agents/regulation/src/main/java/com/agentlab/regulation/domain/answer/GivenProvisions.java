package com.agentlab.regulation.domain.answer;

import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.PieceId;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionPart;
import com.agentlab.regulation.domain.corpus.ProvisionText;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

public final class GivenProvisions {

  private static final Pattern SPACES = Pattern.compile("\\s+");

  private final Map<ProvisionAddress, ProvisionText> known = new HashMap<>();
  private final Map<PieceId, Integer> firstStep = new HashMap<>();
  private final StringBuilder shown = new StringBuilder();

  public synchronized void add(ProvisionText provision, ProvisionPart part, int step) {
    provision.withAllBelow().forEach(text -> known.put(text.provision().address(), text));
    part.pieces().forEach(piece -> firstStep.merge(piece, step, Math::min));
    addShown(part.text());
  }

  public synchronized void addShown(String text) {
    shown.append(normal(text)).append('\n');
  }

  public synchronized Optional<HeldProvision> inFullBefore(int step, ProvisionAddress address) {
    return Optional.ofNullable(known.get(address))
        .filter(text ->
            text.pieceIds().stream().allMatch(piece -> firstStep.getOrDefault(piece, step) < step))
        .map(ProvisionText::provision);
  }

  public synchronized Optional<String> outsideAct(String act) {
    return OutsideActNames.asWritten(normal(act), shown.toString());
  }

  private static String normal(String text) {
    return SPACES.matcher(text.strip()).replaceAll(" ");
  }
}
