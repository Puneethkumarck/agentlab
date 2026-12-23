## ADDED Requirements

### Requirement: Every reply closes the page to other sites
Every reply of the agent, errors included, SHALL carry a content security policy that allows scripts, styles, images and requests from the agent only and nothing else: no form target, no other base address and no frame around the page; and headers that forbid framing, forbid guessing a file type and send no referrer. Status codes and bodies SHALL stay as they are. A request that the web server refuses before the agent sees it is the one exception; its reply holds nothing from the agent.

#### Scenario: Replies of the API
- **WHEN** the API answers with success, or with an error of status 400, 404, 405, 415, 500 or 503
- **THEN** the reply carries the headers

#### Scenario: The page and its files
- **WHEN** a browser loads the page
- **THEN** the page and each of its files carry the headers, no file is blocked or missing, and the console stays empty

#### Scenario: Health
- **WHEN** a program asks for the agent's health
- **THEN** the reply has the same status and body as before. The agent offers no metrics address: metrics leave it over OTLP, which this does not touch

#### Scenario: Page in a frame
- **WHEN** a page at another address puts this page in a frame
- **THEN** the browser does not show it

### Requirement: Another site cannot ask a question
A page of another site SHALL NOT be able to start a question from a person's browser.

#### Scenario: Form of another site
- **WHEN** a question arrives without a content type, or with one that a browser sends to other sites without asking first
- **THEN** the agent refuses it with 415 and asks no model

#### Scenario: Script of another site
- **WHEN** a browser asks whether another site may send a question as JSON
- **THEN** the agent does not allow it
