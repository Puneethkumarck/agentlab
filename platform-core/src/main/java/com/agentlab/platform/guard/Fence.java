package com.agentlab.platform.guard;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

@NoArgsConstructor(access = PRIVATE)
public final class Fence {

  private static final Pattern FENCED =
      Pattern.compile("\\A<([A-Za-z_][\\w-]*) name=\"[^\"]*\">\n(.*)\n</\\1>\\z", Pattern.DOTALL);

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

  public static String escape(String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  public static String unwrap(String text) {
    var fenced = FENCED.matcher(text);
    if (!fenced.matches()) {
      return text;
    }
    return fenced.group(2).replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
  }
}
