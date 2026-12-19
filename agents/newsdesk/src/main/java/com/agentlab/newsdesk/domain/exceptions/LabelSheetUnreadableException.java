package com.agentlab.newsdesk.domain.exceptions;

import java.nio.file.Path;
import java.util.Set;

public class LabelSheetUnreadableException extends RuntimeException {

  private LabelSheetUnreadableException(String message) {
    super(message);
  }

  private LabelSheetUnreadableException(String message, Throwable cause) {
    super(message, cause);
  }

  public static LabelSheetUnreadableException at(Path sheet, String reason, Throwable cause) {
    return new LabelSheetUnreadableException(
        "Could not read or write the label sheet %s: %s".formatted(sheet, reason), cause);
  }

  public static LabelSheetUnreadableException withoutColumns(Path sheet, Set<String> columns) {
    return new LabelSheetUnreadableException(
        "The label sheet %s needs the columns %s".formatted(sheet, columns));
  }
}
