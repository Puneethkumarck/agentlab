## Decisions

- **The owner set the limits** (2026-12-20): 80 words, 10 rows, 4 columns, far below Slack's 100 rows, 20 columns and 10,000 characters. The words of a table do not count toward the 180 words of the text.
- **At least three rows and two columns.** "Three or more items with the same fields" can be checked by code. Every row has as many cells as there are columns.
- **Details stay required beside a table.** They say what the table shows. This keeps the check that was there, and a reader of the text version needs the sentence too.
- **Cells are tidied, not refused.** Backticks would show as characters in a plain cell, and Slack wants a character in each cell. So backticks and double spaces go, and an empty cell becomes "-". An empty table counts as none.
- **The text version has one line per row**, each value with its column name: `- Issue: #97; State: open`. A screen reader then says what a value means.
- **Cells are not escaped in Slack's table.** A `raw_text` cell holds plain characters, so an escaped `&` would show as `&amp;`. The text version is escaped. The checks refuse links that were not read and mentions before that.
- **The text blocks are expanded**, so Slack does not hide a long answer behind "show more".
- **One message.** With blocks, Slack shows the blocks and uses the text for notifications. So the parts of the answer are blocks too: the text, the table, the sources. An answer without a table is posted as before, without blocks.
- **Any refusal in Slack's own words of a message with a table leads to one more call without it**, not only `invalid_blocks`. A bare HTTP status does not, because it does not say that nothing was posted (ADR-0004). Slack names several errors for blocks, and a refusal for another reason is refused again and reported as before. A refusal posts nothing, so there is no double reply.
- **`verbatim` on the text blocks** stops Slack from making links by itself, as `parse=none` does for the text.

## Risks

- [A long list of sources does not fit into one text block of 3,000 characters] → the sources are split over blocks between two lines.
- [The text block with the answer is too long] → Slack refuses the message, and the text version is posted.
