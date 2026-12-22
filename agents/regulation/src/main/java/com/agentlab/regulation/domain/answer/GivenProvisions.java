package com.agentlab.regulation.domain.answer;

import static java.util.Comparator.comparing;

import com.agentlab.regulation.domain.answer.GivenSoFar.GivenPiece;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.PieceId;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionPart;
import com.agentlab.regulation.domain.corpus.ProvisionText;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

public final class GivenProvisions {

  private static final Pattern SPACES = Pattern.compile("\\s+");

  private final Set<ProvisionAddress> added = new LinkedHashSet<>();
  private final Map<ProvisionAddress, ProvisionText> known = new HashMap<>();
  private final Map<PieceId, Integer> firstStep = new HashMap<>();
  private final StringBuilder shown = new StringBuilder();

  public static GivenProvisions goOn(
      GivenSoFar before, Function<ProvisionAddress, ProvisionText> texts) {
    var given = new GivenProvisions();
    before.provisions().stream().map(ProvisionAddress::parse).map(texts).forEach(given::know);
    before
        .pieces()
        .forEach(piece ->
            given.firstStep.put(
                new PieceId(ProvisionAddress.parse(piece.provision()), piece.position()),
                piece.firstStep()));
    given.shown.append(before.shown());
    return given;
  }

  public synchronized GivenSoFar soFar() {
    return new GivenSoFar(
        added.stream().map(ProvisionAddress::toString).toList(),
        firstStep.entrySet().stream()
            .map(piece ->
                new GivenPiece(
                    piece.getKey().provision().toString(),
                    piece.getKey().position(),
                    piece.getValue()))
            .sorted(comparing(GivenPiece::provision).thenComparing(GivenPiece::position))
            .toList(),
        shown.toString());
  }

  public synchronized void add(ProvisionText provision, ProvisionPart part, int step) {
    know(provision);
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

  private void know(ProvisionText provision) {
    added.add(provision.provision().address());
    provision.withAllBelow().forEach(text -> known.put(text.provision().address(), text));
  }

  private static String normal(String text) {
    return SPACES.matcher(text.strip()).replaceAll(" ");
  }
}
