## Decisions

- **Java's own graphics draw the PNG**, as the owner decided. Tried on 2026-12-20 in the agent's container image, without a network: `java.desktop` and a font are there.
- **Boxes in rows, arrows from top to bottom.** Each box stands one row below the lowest box that points to it. An arrow that would close a circle is laid out the other way round and keeps its head. An arrow over several rows gets a place in each row between, so it does not run through a box.
- **Limits: 2 to 8 boxes with names of at most 30 characters, 1 to 10 arrows with labels of at most 20.** The issue asks for about 8 boxes and short labels. Every box has an arrow, so a box alone never stands there and the description names all of them.
- **An arrow names its boxes** by their text, not by a number. That is easier to write right and to check.
- **Code writes the description**, from the arrows: `Question to Claude Opus; Claude Opus to Answer: works`. It cannot say something else than the picture, and with the limits it fits into Slack's 1,000 characters.
- **Labels are drawn as characters.** `drawString` knows no markup, so there is nothing to escape for, and nothing to load. Control and invisible characters and backticks are taken out first.
- **The picture is a second post, after the answer is recorded.** Slack shows an uploaded file only as a message of its own. A failure is logged and ends there. It is not tried again: it would cost a look in the thread to avoid a double picture, for something the answer does not need.
- **The eval saves the diagram**, and the judge reads it with the answer, since its boxes and arrows must rest on the sources too. The facts are looked for in the text alone, because the answer must make sense without the picture.

## Risks

- [The scope `files:write` is missing] → Slack answers `missing_scope`, the log has a warning, and answers go on as before.
- [A crowded diagram is hard to read] → the limits, and a place for each label beside those already drawn.
