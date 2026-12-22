package com.agentlab.regulation.domain.corpus;

public enum ProvisionKind {
  ARTICLE,
  POINT,
  SECTION,
  SUBSECTION,
  PARAGRAPH,
  SUBPARAGRAPH,
  CLAUSE,
  SUBCLAUSE,
  ITEM;

  public boolean isWhole() {
    return this == ARTICLE || this == SECTION;
  }

  public boolean isMainPart() {
    return this == PARAGRAPH || this == SUBSECTION;
  }
}
