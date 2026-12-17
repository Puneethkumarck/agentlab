package com.agentlab.platform.guard;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

/**
 * The one delimiter style for untrusted text in a prompt (AG-P5): a tag named for what it holds,
 * with {@code &}, {@code <} and {@code >} escaped so the text cannot close its fence.
 */
@NoArgsConstructor(access = PRIVATE)
public final class Fence {

  public static String wrap(String tag, String text) {
    return "<" + tag + ">\n" + escape(text) + "\n</" + tag + ">";
  }

  public static String wrap(String tag, String name, String text) {
    return "<"
        + tag
        + " name=\""
        + escape(name).replace("\"", "&quot;")
        + "\">\n"
        + escape(text)
        + "\n</"
        + tag
        + ">";
  }

  static String escape(String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
