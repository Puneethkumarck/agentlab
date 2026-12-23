# regulation-web-page Specification

## Purpose

The regulation assistant's web page: what a person can see and do on it, how the agent serves it, and how it is built and tested without a paid call.

## Requirements

### Requirement: The agent serves its own page
The agent SHALL serve a web page at its own address, from its own jar. The API below `/v1` SHALL stay as it is. A browser SHALL ask the agent before it uses a stored copy of the page.

#### Scenario: Opening the page
- **WHEN** a person opens the agent's address in a browser
- **THEN** the page titled "Regulation assistant" appears

#### Scenario: Page after an upgrade
- **WHEN** a client asks for the page
- **THEN** the reply says `Cache-Control: no-cache` and names no date of last change, since the jar gives every file the same one

#### Scenario: Unknown address below the API
- **WHEN** a client asks for `/v1/nothing`
- **THEN** the reply is a 404 with `AGL-REG-0003`, not the page

### Requirement: The page lists the acts
The page SHALL list the acts that `GET /v1/acts` returns, in that order, each with its title, short name, identifier, version date, number of provisions, licence and origin, and SHALL show the agent's notice. An origin SHALL be a link only when it starts with `http://` or `https://`. Everything from the agent SHALL be shown as text.

#### Scenario: Acts held
- **WHEN** the page is open and the agent has replied
- **THEN** each act shows its title, short name, identifier, version date, number of provisions, licence and a link to its origin, the number of acts is announced, and the notice is shown

#### Scenario: No act held
- **WHEN** the agent replies with an empty list
- **THEN** the page says that 0 acts are held

#### Scenario: Origin that is no web address
- **WHEN** an act's origin is `javascript:alert(1)`
- **THEN** it is shown as text and is not a link

#### Scenario: Marks in a title
- **WHEN** a title holds `<b>`
- **THEN** the page shows those characters

#### Scenario: While the agent has not replied
- **WHEN** the request for the acts is under way
- **THEN** the page says that the acts are being loaded, and a screen reader is told

### Requirement: The page says when the acts cannot be shown
When the acts cannot be shown, the page SHALL say so in a sentence that tells the person what to do, and SHALL announce it. It SHALL show the agent's error code when there is one.

#### Scenario: Agent cannot be reached
- **WHEN** the request for the acts gets no reply
- **THEN** the page says that the agent cannot be reached and to check that it is running

#### Scenario: Agent refuses
- **WHEN** the agent replies with an error and a code
- **THEN** the page says that the acts could not be loaded, and shows the code

#### Scenario: Reply that the page does not understand
- **WHEN** a reply does not have the shape the page expects
- **THEN** the page says that it did not understand the agent, and shows no part of the reply

### Requirement: The page is accessible in light and dark
Every state of the page SHALL pass axe's rules for WCAG 2.2 A and AA, in light and in dark, and SHALL follow the system's setting.

#### Scenario: Each state checked
- **WHEN** the list, the loading message and each error are shown, in light and in dark
- **THEN** axe finds no violation

### Requirement: The build brings its own tools
The build SHALL download pnpm at a pinned version and refuse it when its checksum differs, and pnpm SHALL provide the pinned Node. No machine, image or CI job SHALL need a Node beforehand. Java's test tasks SHALL NOT need the page's tools. Installing the test browser SHALL remove no other browser from the shared cache.

#### Scenario: No Node on the machine
- **WHEN** the page is built where no `node` is on the path
- **THEN** the build succeeds with the pinned Node

#### Scenario: Changed download
- **WHEN** the downloaded pnpm does not have the pinned checksum
- **THEN** the build fails and does not run it

#### Scenario: Java tests alone
- **WHEN** a Java test task of the module runs
- **THEN** no task of the page runs

#### Scenario: Image from a used checkout
- **WHEN** the image is built from a checkout that holds a `node_modules` folder made on a Mac
- **THEN** the folder stays out of the build, and the image serves the page

### Requirement: Both gates cover the page
`make fast` SHALL check the page's types, lint, format, unused code and unit tests. `make check` SHALL also run its component tests with a coverage threshold, and the browser test against the built jar. Tasks whose inputs have not changed SHALL be skipped.

#### Scenario: Mistake in the page's code
- **WHEN** the page's code has a type error, a lint error or a failing unit test
- **THEN** `make fast` fails

#### Scenario: Nothing changed
- **WHEN** a gate runs again and no file has changed
- **THEN** no task of the page runs again

### Requirement: The page is tested against the real agent without a paid call
A browser test SHALL open the page as the built jar serves it, with a real Postgres and a scripted model. It SHALL read the reply through the page's schema in its strict form. The start command SHALL remove every provider key the build knows, and the launcher SHALL refuse to start when it finds one. Nothing the test starts SHALL be left running.

#### Scenario: Acts of the real agent
- **WHEN** the browser test opens the page of the built jar
- **THEN** it shows the made-up act the launcher chose, and the reply fits the strict schema

#### Scenario: Keys in the shell
- **WHEN** the browser test runs with all three provider keys set in the shell
- **THEN** it passes, and the agent sees none of them

#### Scenario: Launcher finds a key
- **WHEN** the launcher starts with a provider key in its environment
- **THEN** it ends with an error that names the variable but not its value, before it starts anything

#### Scenario: After the test
- **WHEN** the browser test has ended
- **THEN** the agent, the scripted model and the Postgres have stopped

#### Scenario: Launcher killed
- **WHEN** the launcher, or the program that started it, is killed
- **THEN** the agent stops by itself

### Requirement: Component tests meet no unprepared request
A component test SHALL fail when the page sends a request for which the test prepared no reply.

#### Scenario: Request without a reply
- **WHEN** a component sends a request that no reply was prepared for
- **THEN** the test fails and names the request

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
