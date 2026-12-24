package com.agentlab.regulation.domain.corpus;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@RequiredArgsConstructor(access = PRIVATE)
public final class ProvisionText {

  private static final Pattern NUMBER = Pattern.compile("\\S+ ");

  private final HeldProvision provision;
  private final List<Piece> pieces;

  private sealed interface Piece {}

  private record Line(String text) implements Piece {}

  private record Below(String number, ProvisionText text) implements Piece {}

  public static ProvisionText of(List<HeldProvision> withAllBelow) {
    var root = withAllBelow.getFirst();
    var below = withAllBelow.subList(1, withAllBelow.size());
    var children =
        below.stream()
            .filter(held -> held.address().parent().filter(root.address()::equals).isPresent())
            .map(child -> of(startingWith(child, below)))
            .toList();
    return new ProvisionText(root, pieces(root, children));
  }

  public HeldProvision provision() {
    return provision;
  }

  public String text() {
    return provision.text();
  }

  public List<ProvisionPart> parts(int maxChars) {
    var packer = new PartPacker(maxChars);
    if (packer.fits(text())) {
      packer.add(text(), pieceIds(), List.of(provision.address()));
    } else {
      fill(packer, "");
    }
    return packer.parts();
  }

  public Set<PieceId> pieceIds() {
    var ids = new HashSet<PieceId>();
    for (var position = 0; position < pieces.size(); position++) {
      switch (pieces.get(position)) {
        case Line line -> ids.add(new PieceId(provision.address(), position));
        case Below below -> ids.addAll(below.text().pieceIds());
      }
    }
    return ids;
  }

  public Stream<ProvisionText> withAllBelow() {
    return Stream.concat(
        Stream.of(this),
        pieces.stream()
            .filter(Below.class::isInstance)
            .map(Below.class::cast)
            .flatMap(below -> below.text().withAllBelow()));
  }

  private void fill(PartPacker packer, String numberInFront) {
    for (var position = 0; position < pieces.size(); position++) {
      var front = position == 0 ? numberInFront : "";
      switch (pieces.get(position)) {
        case Line(var line) ->
            packer.add(front + line, Set.of(new PieceId(provision.address(), position)), List.of());
        case Below(var number, var below) -> {
          var whole = front + number + below.text();
          if (packer.fits(whole)) {
            packer.add(whole, below.pieceIds(), List.of(below.provision().address()));
          } else {
            below.fill(packer, front + number);
          }
        }
      }
    }
  }

  private static List<HeldProvision> startingWith(HeldProvision top, List<HeldProvision> held) {
    var below = top.address() + "(";
    return Stream.concat(
            Stream.of(top),
            held.stream().filter(other -> other.address().toString().startsWith(below)))
        .toList();
  }

  private static List<Piece> pieces(HeldProvision provision, List<ProvisionText> children) {
    if (children.size() == 1 && provision.text().equals(children.getFirst().text())) {
      return List.of(new Below("", children.getFirst()));
    }
    var lines = List.of(provision.text().split("\n", -1));
    var pieces = new ArrayList<Piece>();
    var next = 0;
    for (var child : children) {
      var from = next;
      var at =
          IntStream.range(from, lines.size())
              .filter(line -> numberBefore(child, lines, line).isPresent())
              .findFirst()
              .orElseThrow(() ->
                  ActMalformedException.notReadWhole(
                      child.provision().address().toString(),
                      "its text is not in the provision above it"));
      lines.subList(from, at).forEach(line -> pieces.add(new Line(line)));
      pieces.add(new Below(numberBefore(child, lines, at).orElseThrow(), child));
      next = at + lineCount(child);
    }
    lines.subList(next, lines.size()).forEach(line -> pieces.add(new Line(line)));
    return List.copyOf(pieces);
  }

  private static Optional<String> numberBefore(ProvisionText child, List<String> lines, int at) {
    var end = at + lineCount(child);
    if (end > lines.size()) {
      return Optional.empty();
    }
    var text = String.join("\n", lines.subList(at, end));
    var number = NUMBER.matcher(text);
    return number.lookingAt() && text.equals(number.group() + child.text())
        ? Optional.of(number.group())
        : Optional.empty();
  }

  private static int lineCount(ProvisionText text) {
    return text.text().split("\n", -1).length;
  }
}
