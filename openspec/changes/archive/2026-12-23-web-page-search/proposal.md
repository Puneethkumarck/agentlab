# Proposal: search the provisions on the page

## Why

A person can see which acts the agent holds, but cannot read them (spec #355, stories 23 to 29). The API already searches them without a model. The page also gives up when it is opened while the laws are still being stored.

## What Changes

- The page gets a search: a few words, a choice of acts, and the provisions found with pinpoint, article title and words.
- While the laws are being stored, the search and the list of acts say so and try again by themselves after the time the agent names.
- The launcher of the browser tests can start an agent that is held back from storing its laws until a test lets go.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-web-page`: requirements for the search and for waiting while the laws are stored.

## Impact

- **Code:** the page's folder and the tests' launcher. The agent itself does not change.
