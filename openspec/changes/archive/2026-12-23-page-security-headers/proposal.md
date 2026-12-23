# Proposal: the page is closed to other sites

## Why

The page shows text that a model wrote, and a click on it can cost money (spec #355, stories 38 and 39). Nothing yet tells the browser to refuse foreign scripts, to refuse a frame around the page, or to keep the page's address to itself.

## What Changes

- The agent sends security headers with every reply: the page, the API and its errors, and the health endpoint.
- The page gets an icon of its own, because a browser asks for one and would report a missing file.
- A test shows that another site cannot start a question from a person's browser.
- The threat model covers the browser.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-web-page`: requirements for the headers, for framing, and for questions sent by other sites.

## Impact

- **Code:** one servlet filter in the regulation module, an icon in the page's folder.
- **API:** every reply carries four more headers. Status codes and bodies stay as they are.
