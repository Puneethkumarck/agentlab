package com.agentlab.newsdesk.application.label;

import com.agentlab.newsdesk.domain.exceptions.CorpusUnreadableException;
import com.agentlab.newsdesk.domain.exceptions.LabelSheetRefusedException;
import com.agentlab.newsdesk.domain.exceptions.LabelSheetUnreadableException;
import com.agentlab.newsdesk.domain.label.LabelComparison;
import com.agentlab.newsdesk.domain.label.LabelPass;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LabelCommand {

  static final String USAGE =
      "Usage: write <date> [second] | check <date> [second] | compare <date>";

  private final LabelSheetHandler handler;

  public Result run(List<String> arguments) {
    if (arguments.size() != 2 && !isSecond(arguments)) {
      return Result.failed(List.of(USAGE));
    }
    var pass = isSecond(arguments) ? LabelPass.SECOND : LabelPass.FIRST;
    try {
      var date = LocalDate.parse(arguments.get(1));
      return switch (arguments.getFirst()) {
        case "write" -> Result.ok(List.of("Wrote " + handler.write(date, pass)));
        case "check" -> checked(handler.check(date, pass));
        case "compare" -> compared(date);
        default -> Result.failed(List.of(USAGE));
      };
    } catch (DateTimeParseException notADate) {
      return Result.failed(List.of(USAGE));
    } catch (LabelSheetRefusedException
        | LabelSheetUnreadableException
        | CorpusUnreadableException refusal) {
      return Result.failed(List.of(String.valueOf(refusal.getMessage())));
    }
  }

  private static boolean isSecond(List<String> arguments) {
    return arguments.size() == 3
        && "second".equals(arguments.getLast())
        && !"compare".equals(arguments.getFirst());
  }

  private static Result checked(List<String> problems) {
    return problems.isEmpty()
        ? Result.ok(List.of("The sheet matches its day and every item is labelled"))
        : Result.failed(problems);
  }

  private Result compared(LocalDate date) {
    var problems =
        Stream.concat(
                handler.check(date, LabelPass.FIRST).stream().map("first sheet: %s"::formatted),
                handler.check(date, LabelPass.SECOND).stream().map("second sheet: %s"::formatted))
            .toList();
    return problems.isEmpty() ? Result.ok(lines(handler.compare(date))) : Result.failed(problems);
  }

  private static List<String> lines(LabelComparison comparison) {
    return Stream.concat(
            Stream.of(
                "Same mark, all items: " + shown(comparison.sameMark()),
                "Same mark, items either sheet marks y: "
                    + shown(comparison.sameMarkWhereEitherInScope()),
                "Same category, items both sheets mark y: " + shown(comparison.sameCategory())),
            comparison.differing().stream()
                .map(pair ->
                    "item %d %s: first %s, second %s"
                        .formatted(
                            pair.item().number(),
                            pair.item().link().value(),
                            pair.first(),
                            pair.second())))
        .toList();
  }

  private static String shown(LabelComparison.Share share) {
    return share.of() == 0
        ? "not applicable, no items"
        : String.format(
            Locale.ROOT,
            "%d of %d (%.1f%%)",
            share.same(),
            share.of(),
            100.0 * share.same() / share.of());
  }

  public record Result(boolean succeeded, List<String> lines) {

    public Result {
      lines = List.copyOf(lines);
    }

    static Result ok(List<String> lines) {
      return new Result(true, lines);
    }

    static Result failed(List<String> lines) {
      return new Result(false, lines);
    }
  }
}
