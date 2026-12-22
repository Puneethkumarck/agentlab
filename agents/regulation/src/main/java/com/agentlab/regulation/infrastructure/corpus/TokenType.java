package com.agentlab.regulation.infrastructure.corpus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.regex.Pattern;

@Getter
@RequiredArgsConstructor
enum TokenType {
  UNKNOWN_SOURCE(
      'u',
      "TFEU\\b|TEU\\b|(?:of|(?<=\\bAnnex [IVX]{1,5} )to) (?:(?:the|its|their) )?(?:same |said )?"
          + "(?!"
          + ActNumber.WRITTEN
          + "|(?:Article|Title|Chapter|Annex|Section)(?:s|es)?\\b)"
          + "\\p{Lu}\\p{L}*(?: \\p{Lu}\\p{L}*)*(?: \\d+(?:/\\d+)*(?:/\\p{Lu}+)?)?"),
  ACT('R', ActNumber.WRITTEN),
  THEREOF('z', "thereof\\b"),
  THIS_ACT('r', "this (?:Regulation|Directive|Decision)\\b"),
  THAT_ACT('q', "(?:that|those) (?:Regulation|Directive|Decision)s?\\b"),
  THIS_PROVISION('w', "this (?:Article|paragraph|point|subparagraph)\\b"),
  THAT_PROVISION('h', "[Tt]h(?:at|ose) (?:Article|paragraph|point)s?\\b(?! \\(?\\d)"),
  THAT_DIVISION('d', "[Tt]h(?:at|ose) (?:Title|Chapter)s?\\b(?! (?:\\d|[IVX]+\\b))"),
  THIS_DIVISION('v', "[Tt]his (?:Title|Chapter)\\b"),
  ARTICLE('A', "Articles?\\b"),
  PARAGRAPH('P', "[Pp]aragraphs?\\b"),
  POINT('O', "[Pp]oints?\\b"),
  TITLE('T', "Titles?\\b"),
  CHAPTER('C', "Chapters?\\b"),
  SECTION('S', "Sections? [A-Z]+\\b"),
  ANNEX('X', "Annex(?:es)?\\b"),
  SUBPARAGRAPH(
      's',
      "(?:the )?(?:introductory (?:part|wording)\\b|(?:first|second|third|fourth|fifth|sixth|last)"
          + "(?:(?:,|,? and|,? or) (?:first|second|third|fourth|fifth|sixth|last))*"
          + " (?:subparagraph|sentence|indent)s?\\b)"),
  NUMBER(
      'n',
      "\\d+[a-z]?(?:\\([0-9a-z]+\\))*(?![\\w/%])"
          + "(?! (?:%|EUR|(?:working |calendar )?(?:days?|weeks?|months?|years?)\\b|\\p{Lu}\\p{L}+ \\d{4}))"),
  LABELS('l', "(?:\\([0-9a-z]+\\))+"),
  ROMAN('i', "[IVX]+\\b"),
  AND('&', "(?:, ?)?(?:and|or)\\b"),
  COMMA(',', ","),
  RESPECTIVELY('y', "respectively\\b"),
  TO('>', "to\\b(?: the\\b)?"),
  OF('f', "of\\b(?: the\\b)?");

  private final char code;
  private final Pattern pattern;

  TokenType(char code, String form) {
    this(code, Pattern.compile(form));
  }
}
