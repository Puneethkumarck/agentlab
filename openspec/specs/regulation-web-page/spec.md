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
The page SHALL list the acts that `GET /v1/acts` returns, grouped under a heading for each jurisdiction, the jurisdictions and the acts of each in the agent's order, each act with its title, short name, identifier, version date, number of provisions, licence, origin and notice, and the later amendments its text lacks when there are any. An act held on this machine only SHALL be marked as such. The acts not present SHALL be listed after those held, under a heading of their own, each with its title, jurisdiction, licence and origin, and SHALL NOT be counted as held or offered for a question or a search. An origin SHALL be a link only when it starts with `http://` or `https://`. Everything from the agent SHALL be shown as text.

#### Scenario: Acts held
- **WHEN** the page is open and the agent has replied
- **THEN** each act shows its title, short name, identifier, version date, number of provisions, licence and a link to its origin, its notice stands with it, and the number of acts is announced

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

#### Scenario: Acts of several jurisdictions
- **WHEN** the acts held are of two jurisdictions
- **THEN** each jurisdiction is a heading with its acts below it

#### Scenario: Amendments missing
- **WHEN** an act's text lacks later amendments
- **THEN** they are listed with the act

#### Scenario: Local act
- **WHEN** an act is held on this machine only
- **THEN** the page says so with the act, and says nothing of the kind with the others

#### Scenario: Acts not present
- **WHEN** the agent names acts that are not present here
- **THEN** the page lists them under a heading of their own with title, jurisdiction, licence and origin, and does not count them as held

#### Scenario: No act missing
- **WHEN** every act is held
- **THEN** the page shows no such heading

### Requirement: The page says when the acts cannot be shown
When the acts cannot be shown, the page SHALL say so in a sentence that tells the person what to do, and SHALL announce it. It SHALL show the agent's error code when there is one, except while the laws are being stored, which is no failure.

#### Scenario: Agent cannot be reached
- **WHEN** the request for the acts gets no reply
- **THEN** the page says that the agent cannot be reached and to check that it is running

#### Scenario: Agent refuses
- **WHEN** the agent replies with an error and a code other than `AGL-REG-0203`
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

### Requirement: A person can search the provisions
The page SHALL search the provisions held for a few words, in the acts a person chooses, and show each provision found with its pinpoint, its jurisdiction, the title of its article and its words, in the agent's order and as text. It SHALL say that a search costs nothing, and announce how many provisions were found.

#### Scenario: Provisions found
- **WHEN** a person searches for some words
- **THEN** the page lists the provisions in the agent's order, each with its jurisdiction, and announces their number

#### Scenario: Marks in a provision
- **WHEN** a provision, a pinpoint or a title holds marks such as `<b>`
- **THEN** the page shows them as they are

#### Scenario: No act chosen
- **WHEN** a person chooses no act
- **THEN** all acts are searched

#### Scenario: Some acts chosen
- **WHEN** a person chooses acts with the form's checkboxes
- **THEN** only those are searched

#### Scenario: Keyboard alone
- **WHEN** a person uses only the keyboard
- **THEN** they can type words, choose an act, search and read the results

#### Scenario: A new search
- **WHEN** a person searches again before the first reply has come
- **THEN** the page shows the result of the newer search only, and sends the older one no more

### Requirement: The page says why a search shows nothing
Blank words and words longer than 400 characters SHALL be refused on the page without a request. Words the agent refuses, no result, an unreachable agent and any other failure SHALL each get a clear message.

#### Scenario: Blank or too long words
- **WHEN** a person searches for blank words, or for more than 400 characters
- **THEN** the page says what to change, moves to the words, takes away what an earlier search found and sends nothing

#### Scenario: Words the agent refuses
- **WHEN** the agent refuses the words
- **THEN** the page says to use fewer words or acts

#### Scenario: Nothing found
- **WHEN** no provision is found
- **THEN** the page says so and suggests other words

#### Scenario: Agent cannot be reached during a search
- **WHEN** the agent does not reply
- **THEN** the page says that it cannot be reached and what to do

### Requirement: The page waits while the laws are being stored
When the agent answers `AGL-REG-0203`, the page SHALL say that the laws are still being loaded and try again after the seconds in `Retry-After`, until it gets another reply. A time that is missing or unreadable SHALL count as five seconds, and none SHALL be shorter than one. This SHALL hold for the search and for the list of acts, with no action by the person.

#### Scenario: Page opened right after a start
- **WHEN** a person opens the page while the real agent is still storing its laws, and the agent then finishes
- **THEN** the page first says that it waits, and then shows the acts without a click

#### Scenario: Search before the laws are stored
- **WHEN** a person searches while the laws are being stored
- **THEN** the page says that it waits, and shows the provisions once the agent has them

#### Scenario: Machine without internet
- **WHEN** the browser reports that it is offline and the agent can be reached
- **THEN** the page still loads the acts and searches

### Requirement: A person can ask a question
The page SHALL let a person ask a question about all acts or the ones they choose, and SHALL say that each question costs money. It SHALL refuse a blank question and one longer than 2,000 characters without a request, and show how many characters are left when 200 or fewer are, or how many there are too many. The question SHALL stay in the box after an answer, an ending or a failure.

#### Scenario: Question with no act chosen
- **WHEN** a person asks and has chosen no act
- **THEN** the question goes to the agent for all acts

#### Scenario: Question about chosen acts
- **WHEN** a person asks with the keyboard alone and has chosen an act
- **THEN** the question goes to the agent for that act only

#### Scenario: Blank or too long question
- **WHEN** a person asks a blank question, or one that is too long
- **THEN** the page says what to change, moves to the question and sends nothing, and an earlier answer stays

### Requirement: One click sends one question
A question SHALL be sent once for each click. Only `AGL-REG-0203` SHALL be followed by another try without a click.

#### Scenario: Second click while a question runs
- **WHEN** a person clicks again before the question has ended
- **THEN** no second question is sent, and the scripted model is asked no more often than one question needs

#### Scenario: Nothing sends it again
- **WHEN** a question fails, the connection is lost, the person returns to the tab, or the page is loaded again
- **THEN** no question is sent

#### Scenario: Question before the laws are stored
- **WHEN** the agent refuses a question with `AGL-REG-0203`
- **THEN** the page says that it waits, sends it again after the time named, and then shows that the agent is working

#### Scenario: Agent goes on refusing, or the tab is hidden
- **WHEN** the agent refuses several tries, or the person has gone to another tab
- **THEN** the page goes on trying after the time named, and does not announce that the agent is working

### Requirement: The page shows that the agent is working
While a question runs, the page SHALL show the time passed, that it usually takes some seconds and at most two minutes, and that closing the page may not stop the cost. Start, answer, ending and failure SHALL be announced, and the time passed SHALL not.

#### Scenario: Question running
- **WHEN** the agent has not replied yet
- **THEN** the page shows these, and the time goes on

### Requirement: The answer stands beside the law
The page SHALL show each claim with all its citations, each with pinpoint and words, and the jurisdictions the claim is about, in words; the acts cited with version date, origin, jurisdiction, notice and the later amendments their text lacks; the agent's notice; and the run's ID. Text SHALL be shown as text, and an origin as a link only when it is a web address.

#### Scenario: Answer
- **WHEN** the agent answers
- **THEN** the page shows the question asked, each claim with its jurisdictions beside the words of every provision it cites, the acts with their notices, the agent's notice and the run's ID

#### Scenario: Marks in an answer
- **WHEN** a claim or a provision holds marks such as `<b>`, or an act's origin is no web address
- **THEN** the page shows them as they are, without a link

#### Scenario: No answer
- **WHEN** a run ends without an answer, or a question fails
- **THEN** the page says so in a sentence with the code

#### Scenario: Failure that may have cost money
- **WHEN** the connection is lost, the agent reports a failure after a model may have been asked, or the page cannot read the reply
- **THEN** the page says so, and that the question may still have cost money

### Requirement: Questions and answers stay on the page
The page SHALL put no question and no answer into an address, a history entry, the browser's storage or the console.

#### Scenario: After an answer
- **WHEN** a question has been answered by the real agent
- **THEN** none of these holds the question or the answer

### Requirement: Every ending without an answer is explained
The page SHALL say in a sentence of its own for every code in the assistant's list of error codes why there is no answer and what to do. It SHALL show the code, linked to the list of error codes, in every message about a failure or an ending. `AGL-REG-0203` is no failure while the page waits. A sentence SHALL be announced.

#### Scenario: Code without a sentence
- **WHEN** the list of error codes holds a code that the page has no sentence for
- **THEN** a unit test fails, also when nothing else has changed

#### Scenario: Unknown code
- **WHEN** a run ends, or a call fails, with a code the page does not know
- **THEN** the page shows the general sentence and the code

#### Scenario: Not found
- **WHEN** the laws held do not answer a part of the question
- **THEN** the page names that part, and the outside act when there is one, and no code in these words becomes a link

#### Scenario: Both models fail
- **WHEN** neither model answers
- **THEN** the page says so and shows the run's ID, and sends the question again only on a click

### Requirement: The page works without a mouse, on a small screen and without motion
A person SHALL be able to reach and use everything with the keyboard, in the order in which it stands on the page, with the focus always visible. At 320 pixels wide and at 400 % zoom nothing SHALL scroll sideways or be cut off. With reduced motion set nothing SHALL move. Each view SHALL be a landmark with a heading, and an answer or an ending SHALL have a heading below that of its view.

#### Scenario: Keyboard alone
- **WHEN** a person goes through the page with the Tab key, asks a question and searches
- **THEN** the focus moves through the question, the answer, the search and the acts in this order, and has a visible outline inside the window at every stop, also at 400 % zoom, where only the lower edge of a tall text box may stay below the window

#### Scenario: Longest provision on a small screen
- **WHEN** a search at 320 by 256 pixels finds the longest provision that a search of the real acts can find
- **THEN** all of it can be read by scrolling down only

#### Scenario: Word wider than the screen
- **WHEN** a question, a reply or an act holds a word wider than the screen
- **THEN** the word is broken, and nothing is cut off

#### Scenario: Reduced motion
- **WHEN** the system asks for reduced motion
- **THEN** an animation or a transition on the page does not run

#### Scenario: Jumping between views
- **WHEN** a screen reader lists the landmarks and headings
- **THEN** it finds the banner, the main part, the three views and the answer, and no level is left out

### Requirement: A developer sees a change to the page at once
One command SHALL start a development server for the page that passes API calls on to a running agent. A second command SHALL start an agent that needs no key and answers every question its guards let through with the same sample, so that trying the page costs nothing.

#### Scenario: Page of the development server
- **WHEN** a person opens the development server's address and asks a question
- **THEN** the page shows the acts and the answer of the agent the server passes calls on to

#### Scenario: Any question to the free agent
- **WHEN** a person asks the free agent a question that its guards let through
- **THEN** it answers with a claim that cites a provision of the made-up act, and calls no paid model

#### Scenario: Test without a prepared reply
- **WHEN** a component test sends a call that no reply was prepared for
- **THEN** the call reaches no agent, not even one that runs on the same machine

#### Scenario: Free agent that cannot start
- **WHEN** the free agent finds no Docker
- **THEN** it says so and ends with an error

### Requirement: The page's tools are kept up to date
The tool that updates the repository's other dependencies SHALL also update the page's packages, its Node and its pnpm, with pnpm's checksum for each platform.

#### Scenario: New release of pnpm
- **WHEN** a newer pnpm is old enough to be taken
- **THEN** the update names it and its checksum for each platform the build knows

### Requirement: The README shows the page
The assistant's README SHALL show the page with pictures of an answer beside the law, made with the made-up act, and SHALL say how to open it, what a question costs and how to work on it. The main README SHALL name the page.

#### Scenario: Reader who wants to try the page
- **WHEN** a reader follows the README
- **THEN** they can open the page, and know before the first question that it costs money when the agent has a key

#### Scenario: Developer who wants to change the page
- **WHEN** a developer follows the README
- **THEN** the page runs with the free agent, and the front-end standards are one link away
