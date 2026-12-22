package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.infrastructure.engine.ReadToolResult;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult.Above;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult.OtherPart;
import com.agentlab.regulation.infrastructure.engine.SearchToolResult.Found;

import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class ToolResultFixtures {

  private static final String TITLE = "Duties of keepers";
  private static final String SECOND_PART =
      "(b) keep a record that shows:\n(i) the date of the test; and\n(ii) the name of the person who"
          + " tested it.";
  private static final String FIRST_PART =
      "A keeper shall:\n(a) test each paper lantern before its sale;";
  private static final String MORE_PARTS =
      "This is one part. Call read_provision with the same address and another part for the rest."
          + " Until you have every part, cite only provisions that are whole in the parts you have.";

  public static final Found DUTIES_FOUND = found(FIRST_PART + "\n" + SECOND_PART, false);
  public static final Found DUTIES_SHORTENED = found("A keeper shall:\n(a) …", true);

  public static final ReadToolResult DATE_READ =
      ReadToolResult.builder()
          .address("lantern:3(1)(b)(i)")
          .pinpoint("Lantern Regulation Art. 3(1)(b)(i)")
          .articleTitle(TITLE)
          .above(
              List.of(
                  new Above("lantern:3(1)", "A keeper shall:"),
                  new Above("lantern:3(1)(b)", "keep a record that shows:")))
          .part(1)
          .text("the date of the test; and")
          .otherParts(List.of())
          .build();
  public static final ReadToolResult DUTIES_FIRST_PART =
      part(1, FIRST_PART, new OtherPart(2, List.of("lantern:3(1)(b)")));
  public static final ReadToolResult DUTIES_SECOND_PART =
      part(2, SECOND_PART, new OtherPart(1, List.of("lantern:3(1)(a)")));

  private static Found found(String text, boolean shortened) {
    return new Found("lantern:3(1)", "Lantern Regulation Art. 3(1)", TITLE, text, shortened);
  }

  private static ReadToolResult part(int number, String text, OtherPart other) {
    return ReadToolResult.builder()
        .address("lantern:3(1)")
        .pinpoint("Lantern Regulation Art. 3(1)")
        .articleTitle(TITLE)
        .above(List.of())
        .part(number)
        .text(text)
        .otherParts(List.of(other))
        .note(MORE_PARTS)
        .build();
  }
}
