package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.MarkdownTable;
import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToAnnex;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record ReferenceReport(List<Act> acts, List<ReferenceCheck> checks) {

  private static final String NOTHING = "nothing";
  private static final MarkdownTable TOTALS =
      new MarkdownTable(
          List.of(
              "Act",
              "References",
              "To provisions",
              "To a title or chapter",
              "Into another act",
              "To an annex",
              "Not understood",
              "Defined terms"));
  private static final MarkdownTable NOT_UNDERSTOOD =
      new MarkdownTable(List.of("Provision", "Text"));
  private static final MarkdownTable CHECKED =
      new MarkdownTable(
          List.of(
              "Provision", "Words drawn", "What it names", "What the reader made of it", "Right"));

  public static String written(ReferenceTarget target) {
    return switch (target) {
      case ToProvision(var address) -> address.toString();
      case ToDivision(var act, var name) -> name;
      case ToOutsideAct(var act, var place) -> place.isEmpty() ? act : act + ": " + place;
      case ToAnnex(var annex) -> annex;
      case NotUnderstood() -> "not understood";
    };
  }

  public String asMarkdown() {
    return """
    # What the law's references lead to

    Written by `./gradlew :agents:regulation:referenceReport`, which is free and needs neither a key nor Docker. Do not edit it by hand: a unit test compares it with a fresh one.

    A reference is one place in a provision's own text that names another provision, a title, a chapter or an annex. A list or a range is one reference, however many provisions it leads to.

    ## In total

    %s

    ## Not understood

    These lead nowhere. The reader reports what it cannot read whole and does not guess.

    %s

    %s\
    """
        .formatted(
            table(TOTALS, acts.stream().map(ReferenceReport::totals)),
            table(
                NOT_UNDERSTOOD,
                all().filter(ReferenceReport::isNotUnderstood).map(ReferenceReport::unread)),
            checks.stream().map(this::checked).collect(Collectors.joining("\n")));
  }

  private String checked(ReferenceCheck check) {
    return """
    ## Checked by hand: %s

    %d mentions, drawn at random (seed %d) from the act's text and not from what the reader found, were checked by %s. Of these, %d were right at the first reading and %d are right now.

    %s
    """
        .formatted(
            nameOfTheActOf(check),
            check.references().size(),
            check.seed(),
            check.checkedBy(),
            check.references().stream()
                .filter(checked -> checked.firstReadAs().isEmpty() && isRight(checked))
                .count(),
            check.references().stream().filter(this::isRight).count(),
            table(CHECKED, check.references().stream().map(this::verdict)));
  }

  private String nameOfTheActOf(ReferenceCheck check) {
    var from = check.references().getFirst().from();
    return acts.stream()
        .map(Act::details)
        .filter(details -> from.startsWith(details.key() + ":"))
        .map(ActDetails::shortName)
        .findFirst()
        .orElseThrow();
  }

  private static List<String> totals(Act act) {
    var references = act.structure().references();
    return List.of(
        act.details().shortName(),
        count(references, ReferenceTarget.class),
        count(references, ToProvision.class),
        count(references, ToDivision.class),
        count(references, ToOutsideAct.class),
        count(references, ToAnnex.class),
        count(references, NotUnderstood.class),
        String.valueOf(act.structure().terms().size()));
  }

  private static String count(List<Reference> references, Class<? extends ReferenceTarget> kind) {
    record Place(String from, int position) {}
    return String.valueOf(
        references.stream()
            .filter(reference -> kind.isInstance(reference.target()))
            .map(reference -> new Place(reference.from().toString(), reference.position()))
            .distinct()
            .count());
  }

  private static boolean isNotUnderstood(Reference reference) {
    return reference.target() instanceof NotUnderstood;
  }

  private static List<String> unread(Reference reference) {
    return List.of(reference.from().toString(), reference.text());
  }

  private List<String> verdict(CheckedReference checked) {
    var first =
        checked.firstReadAs().isEmpty()
            ? ""
            : ", first read as " + String.join("; ", checked.firstReadAs());
    return List.of(
        checked.from(),
        checked.words(),
        String.join("; ", checked.names()),
        String.join("; ", readAt(checked)),
        (isRight(checked) ? "yes" : "no") + first);
  }

  private boolean isRight(CheckedReference checked) {
    return readAt(checked).equals(checked.names());
  }

  private List<String> readAt(CheckedReference checked) {
    var read =
        all()
            .filter(reference -> reference.from().toString().equals(checked.from()))
            .filter(reference ->
                reference.position() <= checked.position()
                    && checked.position() < reference.position() + reference.text().length())
            .map(reference -> written(reference.target()))
            .toList();
    return read.isEmpty() ? List.of(NOTHING) : read;
  }

  private Stream<Reference> all() {
    return acts.stream().flatMap(act -> act.structure().references().stream());
  }

  private static String table(MarkdownTable table, Stream<List<String>> rows) {
    var lines =
        rows.map(cells ->
                cells.stream()
                    .map(cell -> cell.replace("|", "\\|"))
                    .collect(Collectors.joining(" | ", "| ", " |")))
            .toList();
    return lines.isEmpty()
        ? "None."
        : Stream.concat(Stream.of(table.header(), table.separator()), lines.stream())
            .collect(Collectors.joining("\n"));
  }
}
