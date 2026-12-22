package com.agentlab.regulation.domain.answer;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.PieceId;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionPart;
import com.agentlab.regulation.domain.corpus.ProvisionText;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

public final class GivenProvisions {

  private static final Pattern ACT_NUMBER = Pattern.compile("\\d+/\\d+");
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

  public synchronized boolean names(String act) {
    var numbers = numbers(act);
    return numbers.isEmpty()
        ? shown.indexOf(normal(act)) >= 0
        : numbers(shown).containsAll(numbers);
  }

  private static Set<String> numbers(CharSequence text) {
    return ACT_NUMBER.matcher(text).results().map(MatchResult::group).collect(toUnmodifiableSet());
  }

  private static String normal(String text) {
    return SPACES.matcher(text.strip()).replaceAll(" ").toLowerCase(Locale.ROOT);
  }
}
