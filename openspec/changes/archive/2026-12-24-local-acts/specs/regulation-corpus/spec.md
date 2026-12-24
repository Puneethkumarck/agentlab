## ADDED Requirements

### Requirement: An act can be held on one machine only
The manifest SHALL say of every act whether it is local. The file of a local act SHALL be read from a folder of its own, set by `regulation.corpus.local-directory`. When the file is there and has the manifest's SHA-256, the act SHALL be held like any other. When it is missing, the agent SHALL start without the act. When it differs or cannot be read, the start SHALL fail with a message that names the file.

#### Scenario: File present
- **WHEN** the agent starts with the file of a local act in the local folder
- **THEN** questions and searches find its provisions

#### Scenario: File missing
- **WHEN** the file, or the whole local folder, is missing
- **THEN** the agent starts and holds the other acts

#### Scenario: File different
- **WHEN** the file does not have the SHA-256 of the manifest
- **THEN** the start fails and names the file

#### Scenario: File added or removed
- **WHEN** the agent starts again after a local file was added or removed
- **THEN** what is stored is replaced, and the act is held or no longer held

#### Scenario: Manifest does not say
- **WHEN** an entry of the manifest leaves out whether the act is local
- **THEN** the start fails and names the manifest

#### Scenario: File of a committed act missing
- **WHEN** the file of an act that is not local is missing
- **THEN** the start fails and names the file

### Requirement: A local act is never published
Git and the image build SHALL ignore the local folder. No file of a local act SHALL be committed. No committed report, eval file, recording or picture description SHALL name a provision of a local act, by address or by pinpoint. Reports, evals and recordings SHALL be made from committed acts only, and every check SHALL give the same result whether or not a local file is present.

#### Scenario: File in the local folder
- **WHEN** a file lies in the local folder
- **THEN** git and the image build leave it out

#### Scenario: Report names a local act
- **WHEN** a committed report holds the address or the pinpoint of a provision of a local act
- **THEN** a test fails and names the file and the words

#### Scenario: Committed files today
- **WHEN** the check runs on the repository
- **THEN** it finds nothing

## MODIFIED Requirements

### Requirement: Acts are official files, kept unchanged
The regulation assistant SHALL read its acts from a folder (`regulation.corpus.directory`) that holds a manifest and one file for each act. The manifest SHALL give each act a key, a short name, a title, an official identifier, a version date, an origin URL, a licence, whether it is local, and the file's SHA-256. The agent SHALL never write to the folder. The start SHALL fail, naming the file, when the file of an act that is not local is missing, or when a file's SHA-256 differs from the manifest's. A local act has its file in a folder of its own and may be missing ("An act can be held on one machine only").

#### Scenario: MiCA in the default folder
- **WHEN** the default folder is read
- **THEN** it holds MiCA (CELEX 02023R1114-20240109), version 2024-01-09, licensed CC BY 4.0, and the file's SHA-256 is the manifest's

#### Scenario: File changed by a byte
- **WHEN** an act's file differs from the manifest's SHA-256
- **THEN** the agent does not start, and the message names the file

### Requirement: A caller sees which acts are held
Once the laws are stored, `GET /v1/acts` SHALL list each act held, in the manifest's order, with its key, short name, title, identifier, version date, origin, licence, number of provisions, jurisdiction, notice, missing amendments and whether it is held on this machine only. It SHALL also list each local act that is not held, with its key, short name, title, identifier, version date, origin, licence and jurisdiction. The list's own notice SHALL hold the notice of every act held, each once. A failure SHALL be an API error with an `AGL-REG` code.

#### Scenario: Acts listed
- **WHEN** a caller asks for the acts
- **THEN** the reply lists them with version date, number of provisions, jurisdiction, notice and missing amendments, and carries the notices of all of them, a repeated one once

#### Scenario: Database down
- **WHEN** Postgres cannot be reached
- **THEN** the reply is status 500 with `AGL-REG-0004` and no internal detail

#### Scenario: Local act held
- **WHEN** the file of a local act is present and matches
- **THEN** the act is listed and marked as local, and no committed act is

#### Scenario: Local act not present
- **WHEN** the file of a local act is missing
- **THEN** the act is not among those held, and the reply names it as not present, with its origin and licence
