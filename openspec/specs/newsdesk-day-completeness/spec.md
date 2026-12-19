# newsdesk-day-completeness Specification

## Purpose

Decides for any date whether its news day can be trusted, and from which captures it is frozen, so a day is refused or marked before any model call and never changes once it was read.

## Requirements

### Requirement: A dated feed passes when its captures leave no gap
A feed with publish times SHALL pass when one of its captures holds an item published at or before 00:00 UTC of the day, one was taken at or after the day's end, and each capture between those two holds an item published at or before the time the previous one was taken.

#### Scenario: Captures that link up
- **WHEN** a capture reaches back to 00:00 UTC, the next reaches back to it, and that one was taken after the day ended
- **THEN** the feed passes

#### Scenario: Start of the day not reached
- **WHEN** the oldest item of the feed's captures was published after 00:00 UTC
- **THEN** the feed has a gap because the start of the day was not reached

#### Scenario: Nothing after the day
- **WHEN** the feed's last capture was taken before the day ended
- **THEN** the feed has a gap because it was not captured after the day

#### Scenario: Items missed between captures
- **WHEN** a capture's oldest item was published after the previous capture was taken
- **THEN** the feed has a gap because items were missed between captures

#### Scenario: A later capture reaches all the way back
- **WHEN** items were missed between two captures and a capture after the day holds an item published at or before 00:00 UTC
- **THEN** the feed passes

### Requirement: An undated feed passes only when its captures share items
A feed without publish times SHALL pass only when one capture was taken before the day, one at or after its end, and each capture between them shares at least one item with the one before it.

#### Scenario: Captures that share items
- **WHEN** captures before, during and after the day each share an item with the previous one
- **THEN** the feed passes

#### Scenario: No capture before the day
- **WHEN** the feed's first capture was taken at or after 00:00 UTC of the day
- **THEN** the feed has a gap because the start of the day was not reached

#### Scenario: Nothing shared
- **WHEN** two consecutive captures share no item
- **THEN** the feed has a gap because items were missed between captures

### Requirement: A failed fetch matters only when it leaves a gap
A fetch that failed, that gave no readable item, or that gave a dated feed no readable publish time SHALL NOT count as a capture of its feed, and the feed's other captures SHALL be judged as if it had not been tried. A manifest that names no feed SHALL fail with an error naming the file.

#### Scenario: Failure without a gap
- **WHEN** a feed's fetch fails in one capture and the next one reaches back to the capture before it
- **THEN** the feed passes

#### Scenario: Failure that leaves a gap
- **WHEN** the only capture after the day fails for a feed
- **THEN** the feed has a gap

#### Scenario: A feed that always fails
- **WHEN** every fetch of a named feed failed
- **THEN** the feed has a gap because no items were captured

#### Scenario: Dated feed without a readable date
- **WHEN** the only capture after the day gives a dated feed items whose dates cannot be read
- **THEN** the feed has a gap

#### Scenario: Empty manifest
- **WHEN** a capture's manifest has no lines
- **THEN** reading the corpus fails with an error naming the manifest

### Requirement: Pages of a feed are judged as one feed
The pages of one feed SHALL be judged together as one feed. In one capture its reach SHALL come from its pages up to the first one without items.

#### Scenario: The last page reaches back
- **WHEN** only a feed's last page holds an item published before 00:00 UTC
- **THEN** the feed reaches back to the start of the day and counts as one feed

#### Scenario: A page in the middle fails
- **WHEN** page 2 of 3 fails in a capture and page 3 holds the oldest items
- **THEN** page 3 does not count for that capture's reach

### Requirement: The feeds that count are those named around the day
The feeds judged for a day SHALL be those named by the manifests from the last capture before the day to the capture being tried, whether their fetch succeeded or not.

#### Scenario: Feed added later
- **WHEN** a feed first appears in a capture after the one that completed the day
- **THEN** the day is complete without it

#### Scenario: Feed retired earlier
- **WHEN** a feed was last named in a capture before the last one before the day
- **THEN** the day is judged without it

### Requirement: A complete day is frozen at the capture that completes it
A day SHALL be complete at the first capture, taken at or after its end and up to its deadline, at which every feed that counts passes. It SHALL be built only from the captures up to that one.

#### Scenario: Later captures
- **WHEN** a capture after the freezing one holds another item published on the day
- **THEN** the day does not hold it and is still complete

#### Scenario: Completed at the deadline
- **WHEN** the capture that completes the day was taken exactly at the deadline
- **THEN** the day is complete

### Requirement: An incomplete day waits for its deadline
The deadline SHALL be a configured time after the day's end, 48 hours by default. It has passed only when the corpus holds a capture taken after it; no clock SHALL be read. Before that, an incomplete day SHALL be not ready yet.

#### Scenario: No capture after the deadline
- **WHEN** a day is incomplete and the corpus ends at or before its deadline
- **THEN** the day is not ready yet

#### Scenario: Corrupt capture after the deadline
- **WHEN** a capture taken after a day's deadline cannot be read
- **THEN** the day's state and items do not change

### Requirement: A day with few gaps is partial, with many it is refused
A day still incomplete when its deadline has passed SHALL be frozen from the captures taken up to the deadline. It SHALL be partial when the feeds with a gap are at most a configured share of the feeds that count, half by default, and SHALL have too many gaps otherwise.

#### Scenario: Exactly half
- **WHEN** 2 of 4 feeds have a gap
- **THEN** the day is partial

#### Scenario: More than half
- **WHEN** 2 of 3 feeds have a gap
- **THEN** the day has too many gaps and no items are given

#### Scenario: Completed too late
- **WHEN** only a capture taken after the deadline would complete the day
- **THEN** the day is partial and holds nothing from that capture

#### Scenario: Undated feed with a gap
- **WHEN** an undated feed has a gap in a partial day
- **THEN** the day holds none of its items

### Requirement: An incomplete day names its gaps
A day that is not ready yet, partial or has too many gaps SHALL name each feed with a gap, in name order, with one reason: no items captured, start of the day not reached, not captured after the day, or items missed between captures.

#### Scenario: Two feeds with different gaps
- **WHEN** one feed missed items between captures and another was not captured after the day
- **THEN** the state names both feeds, each with its own reason

### Requirement: A date outside the corpus is not captured
A date SHALL be not captured when the corpus holds no capture taken on or after it, or when it is before the date of the first capture. Any other date SHALL be judged by the rules above.

#### Scenario: After the last capture
- **WHEN** every capture was taken before the date
- **THEN** the day is not captured

#### Scenario: Before the first capture
- **WHEN** the date is before the date of the first capture
- **THEN** the day is not captured

#### Scenario: Date of the first capture
- **WHEN** the first capture ever was taken on the date and reaches back to 00:00 UTC only for some feeds
- **THEN** the day is judged by its gaps

### Requirement: Fixture days cover every state
The fixture days SHALL hold at least one day in each state, including a partial day with a gap in exactly half of its feeds, a day only a capture after its deadline would complete, and a day completed at its deadline.

#### Scenario: Each fixture day
- **WHEN** the state of each fixture day is asked for
- **THEN** it is the one its README names
