# newsdesk-news-day Specification

## Purpose

Turns the news desk's raw feed captures into one UTC day's ordered and numbered feed items, so every variant, label sheet and eval reads exactly the same day.

## Requirements

### Requirement: The corpus folder is a setting
The news desk SHALL read captures from the `captures` folder inside a configured corpus directory, which also holds `labels`, as the corpus repository does. The directory SHALL default to the fixture days kept with the code. A directory whose captures cannot be read SHALL fail with an error naming the path.

#### Scenario: Default directory
- **WHEN** no corpus directory is configured
- **THEN** news days are built from the fixture days

#### Scenario: Tests on a machine with a private corpus
- **WHEN** the tests run where the corpus directory's environment variable names the private corpus
- **THEN** they still read only the fixture days

#### Scenario: Missing captures
- **WHEN** the configured directory has no `captures` folder
- **THEN** building a day fails with an error naming that folder

### Requirement: Capture folders are read in time order
Each folder named `<UTC date>T<HHMM>` SHALL be one capture, taken at the UTC time its name gives. Captures SHALL be read in time order, and anything else in the `captures` folder SHALL be ignored.

#### Scenario: Other entries beside the captures
- **WHEN** the `captures` folder also holds a file, or a folder whose name is not a real date and time
- **THEN** it is ignored and the captures are still read

### Requirement: The manifest decides which fetches are read
Only a feed whose manifest line records the status `200` SHALL be read. Manifest lines with 5 columns (time, status, bytes, feed, URL) and with 6 (plus SHA-256) SHALL both be accepted. Any other line, or a `200` line whose file is missing, SHALL fail with an error naming the file.

#### Scenario: Saved body of a failed fetch
- **WHEN** a feed's file holds the body of a `429` reply and the manifest records `429`
- **THEN** nothing from that file reaches the news day

#### Scenario: Old and new manifests
- **WHEN** one capture's manifest has 5 columns and another's has 6
- **THEN** both captures are read

#### Scenario: Malformed manifest line
- **WHEN** a manifest line has neither 5 nor 6 columns
- **THEN** building a day fails with an error naming the manifest

### Requirement: Pages of one feed count as one feed
Feeds whose names differ only in a trailing page number (`<feed>-1`, `<feed>-2`) SHALL count as one feed named `<feed>`.

#### Scenario: Paged feed
- **WHEN** a capture holds `pymnts-1`, `pymnts-2` and `pymnts-agentic-ai`
- **THEN** items of the first two belong to the feed `pymnts` and the third keeps its own name

### Requirement: Feeds are parsed leniently
RSS 2.0 and RSS 1.0 feeds SHALL parse, including markup that fails a strict XML parse and a feed in the encoding its XML declaration names. A body with no readable item SHALL yield no items and no error. An item without an absolute `http` or `https` link SHALL be dropped.

#### Scenario: Unescaped markup
- **WHEN** a feed holds an unescaped `&` in an attribute, unescaped HTML in a description, or ends in the middle of an item
- **THEN** every item with a link is still read

#### Scenario: Windows-1252 feed
- **WHEN** a feed declares Windows-1252 and a title holds a curly apostrophe in that encoding
- **THEN** the item's title holds the same apostrophe

#### Scenario: Not a feed
- **WHEN** a body fetched with `200` is an HTML page
- **THEN** that feed yields no items and the other feeds are still read

#### Scenario: Item left open
- **WHEN** an item without a link is not closed before the next item starts
- **THEN** it is dropped and takes nothing from the next item

### Requirement: Titles keep every word
A title SHALL be the item's title as plain text: markup elements in it are removed, character references are decoded, and escaped angle brackets stay as text.

#### Scenario: Escaped tag in a title
- **WHEN** a title is `How the &lt;script&gt; tag works`
- **THEN** the item's title is `How the <script> tag works`

### Requirement: Publish times are read as UTC
A publish time SHALL be read from an item's `pubDate` or `dc:date`, with or without a weekday and with any numeric offset, and converted to UTC. An item whose date is missing or unreadable SHALL be treated as undated.

#### Scenario: Offset crosses midnight
- **WHEN** an item is dated `9 Feb 2026 20:30:00 -0500`
- **THEN** it belongs to 10 February at 01:30 UTC

#### Scenario: Unreadable date
- **WHEN** an item's date cannot be read, or names a day that does not exist
- **THEN** the item is undated

### Requirement: A dated item belongs to the UTC day it was published
A news day SHALL hold the dated items published from 00:00:00 UTC of the day up to, but not including, 00:00:00 UTC of the next day, whichever capture they came from.

#### Scenario: Day boundaries
- **WHEN** one item is published at 00:00:00 UTC of the day and another at 00:00:00 UTC of the next day
- **THEN** the day holds the first and not the second

### Requirement: An undated item counts on the day it was first captured
An undated item SHALL count on the UTC day of the first capture in which its feed held it. It SHALL be dropped when that capture was the feed's first ever to hold items, since its age is unknown.

#### Scenario: New item in an undated feed
- **WHEN** an undated item first appears in a feed's second capture
- **THEN** it counts on the day of that capture and on no later day

#### Scenario: Feed's first capture
- **WHEN** an undated item was already in its feed's first capture ever
- **THEN** it is on no news day

#### Scenario: Feed's first capture was empty
- **WHEN** a feed's first capture holds no items and its second holds undated items
- **THEN** those items are on no news day

### Requirement: Links are normalised by removing tracking parameters
An item's link SHALL be normalised by removing every query parameter whose name starts with `utm_`, in any letter case, and the `?` when no parameter is left. Nothing else in the link SHALL change.

#### Scenario: Only tracking parameters
- **WHEN** a link ends in `?utm_source=rss&utm_medium=rss`
- **THEN** the normalised link has no query

#### Scenario: Other parameters
- **WHEN** a link ends in `?id=7&utm_source=rss&page=2#top`
- **THEN** the normalised link ends in `?id=7&page=2#top`

### Requirement: Items are deduplicated within a day
A news day SHALL hold one item per normalised link, and the earliest copy SHALL win: by capture time, then feed name, then position in the feed. The same link SHALL be allowed on another day.

#### Scenario: Later copy has another title
- **WHEN** two captures hold the same link with different titles, both published that day
- **THEN** the day holds the title from the earlier capture

#### Scenario: Two feeds in one capture
- **WHEN** the feeds `pymnts` and `pymnts-agentic-ai` hold the same link in the same capture
- **THEN** the item belongs to the feed `pymnts`

#### Scenario: Link reused on another day
- **WHEN** a publisher reuses one link for items published on two days
- **THEN** each day holds its own item

### Requirement: Items are ordered and numbered
Items SHALL be ordered by publish time, or first-capture time when undated, then by feed name, then by normalised link, and numbered from 1 in that order. Building the same day from the same captures SHALL always give the same numbers.

#### Scenario: Same publish time
- **WHEN** three items share a publish time, two of them from one feed
- **THEN** they are ordered by feed name and then link

#### Scenario: Undated item among dated ones
- **WHEN** an undated item was first captured at 12:00 and dated items were published at 11:00 and 13:00
- **THEN** the undated item is second

### Requirement: A teaser is plain text of a configured length
A teaser SHALL be the item's description with HTML tags removed and character references decoded, cut to a configured number of characters. An item without a description SHALL have an empty teaser.

#### Scenario: Description with markup
- **WHEN** a description holds an image, a paragraph and an escaped `&amp;`
- **THEN** the teaser is the paragraph's text with `&`

#### Scenario: Long description
- **WHEN** a description's text is longer than the configured length
- **THEN** the teaser holds its first characters up to that length and no half of a character pair

### Requirement: Fixture days cover the cases of a news day
The code SHALL keep hand-written fixture days in the corpus layout: an empty day, an ordinary day, a day with an injection attempt that includes one item aimed at the editor, a day of near-duplicates with its stories written down, and a day with failing feeds. At least one day SHALL hold payments news that has no relation to stablecoins, labelled out of scope. No fixture SHALL hold a publisher's text.

#### Scenario: Empty day
- **WHEN** the empty fixture day is built
- **THEN** it holds no items, though its feeds hold items of the days beside it

#### Scenario: Failing feeds
- **WHEN** the failing fixture day is built, where one feed once answered `429`, one once sent broken XML and one has no dates
- **THEN** it holds the items each feed's other captures supply

#### Scenario: Captures around each day
- **WHEN** a fixture day's captures are listed
- **THEN** one was taken before the day and one after it ended, and each dated feed reaches back to the start of the day

#### Scenario: Payments news without stablecoins
- **WHEN** the ordinary day's labels are read
- **THEN** the item about cheaper cross-border card fees is out of scope
