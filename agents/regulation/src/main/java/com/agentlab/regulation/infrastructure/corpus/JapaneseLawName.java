package com.agentlab.regulation.infrastructure.corpus;

import java.util.Optional;
import java.util.regex.Pattern;

record JapaneseLawName(String name, int start, int end) {

  static final String THAT_ACT = "that Act";
  static final String UNKNOWN = "";

  private static final String NOT_A_NAME =
      "(?!(?:The|This|Any|Each|Every|If|Under|In|With|A|An|Act|Articles?|Chapter|Section|Cabinet|Ministry)\\b)";
  private static final String TITLED =
      "Act (?:on|for|against|[A-Z][a-z]+ing)\\b"
          + "(?:(?:, etc\\.(?= of [A-Z]))?"
          + "(?: (?:of|the|by|in|into|under|on|for|to|with|against|and(?! the\\b)))* "
          + NOT_A_NAME
          + "[A-Z0-9][\\w'-]*)+"
          + "(?:(?:, the [A-Z]\\w+ of [A-Z]\\w+)+, and [A-Z]\\w+(?: [A-Z]\\w+)*)?"
          + "(?:(?<=\\d), etc\\.)?";
  private static final String NAMED =
      NOT_A_NAME
          + "[A-Z][\\w'-]*(?: (?:(?:and|of|for) )?"
          + NOT_A_NAME
          + "[A-Z][\\w'-]*)*? (?:Act|Code)";
  private static final String ORDER =
      "(?:Cabinet(?: Office)?|Ministry of [A-Z]\\w+) Order|order of the competent ministry";

  static final String FORM =
      "\\b(?:(?<law>%s|%s)(?!\\w)(?: \\(Act No\\. \\d+ of \\d+\\))?|(?<order>%s))"
          .formatted(TITLED, NAMED, ORDER);

  private static final Pattern AN_ORDER = Pattern.compile(ORDER);
  private static final Pattern CUT_IN_TWO = Pattern.compile("\\b[A-Z][a-z]+\\. $");
  private static final Pattern OF_ANOTHER_NAME =
      Pattern.compile(" of (?:the )?(?!Chapter|Section|Article)[A-Z]");
  private static final Pattern BEHIND_A_PLACE =
      Pattern.compile(" of (?:the )?(?:(?<that>that Act)\\b|%s)".formatted(FORM));

  static JapaneseLawName startingAt(String name, int start, int end, String text) {
    var isCutShort = CUT_IN_TWO.matcher(text.substring(0, start)).find();
    return new JapaneseLawName(isCutShort ? UNKNOWN : name, start, end);
  }

  static Optional<JapaneseLawName> behind(int end, String text) {
    var law = BEHIND_A_PLACE.matcher(text).region(end, text.length()).useTransparentBounds(true);
    if (!law.lookingAt()) {
      return OF_ANOTHER_NAME.matcher(text).region(end, text.length()).lookingAt()
          ? Optional.of(new JapaneseLawName(UNKNOWN, end, end))
          : Optional.empty();
    }
    var name =
        Optional.ofNullable(law.group("that"))
            .or(() -> Optional.ofNullable(law.group("law")))
            .orElseGet(() -> law.group("order"));
    return Optional.of(new JapaneseLawName(name, law.start(), law.end()));
  }

  boolean isUnknown() {
    return name.equals(UNKNOWN);
  }

  boolean isThatAct() {
    return name.equals(THAT_ACT);
  }

  boolean isAnOrder() {
    return AN_ORDER.matcher(name).matches();
  }
}
