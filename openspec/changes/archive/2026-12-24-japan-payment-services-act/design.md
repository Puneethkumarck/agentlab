# Design: Japan's Payment Services Act

## Context

The Word file has one style for each level: article (`enf3`), paragraph (`enf4`), item (`enf6`), sub-item (`enf9`), and for captions, chapters and sections. Five tables stand between paragraphs. Every number is written in the text. The supplementary provisions are only named in the contents.

## Decisions

- **The levels come from the styles, the numbers from the text,** and each number must follow the one before. Two sources that must agree catch a file that changed its form.
- **An unnumbered first paragraph is paragraph 1** (spec #381), as Japanese law counts. Its text shows no number, because the law shows none.
- **Items and sub-items are points,** the kind that lettered and numbered parts of EU acts have. No new kind is needed.
- **An article without a caption takes the heading of its section or chapter,** such as "Penal Provisions". A search needs a title in front, and an invented one would not be the law's.
- **Chapters and sections are divisions,** as the titles and chapters of MiCA are.
- **A table is one line for each row,** its cells between bars. A cell that spans rows is repeated in each of them: the model reads a long table in parts, and a row without the article it is about would mislead.
- **What stands before the first chapter is left out:** name, number and contents. After it, a paragraph of an unknown style stops the start.
- **Readers get bytes, not text,** since a Word file is a ZIP file. The JDK and jsoup read it; no library is added.
- **Long own words are embedded in pieces.** Lines are packed into pieces that fit, and a line that is too long is packed by words. The closest piece gives the provision its rank by meaning; the words are ranked over the whole text. No text is cut or averaged, as before. Cutting tables into provisions of their own was rejected, because nobody cites the row of a table.
- **The title of the act names Japan,** because the model is told acts by name and title, and other countries have a Payment Services Act too. The prompt itself changes in #385.
