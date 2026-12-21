## Decisions

- **The name is "answer kind"** (`AnswerKind`). The answer key of the evals has a `kind` of its own, for what a question tests.
- **The model sends a word, and the mapper looks it up.** An enum in the tool's arguments would turn an unknown word into an unreadable call, whose error does not name the four words. As text, it becomes a problem like any other, and the model is told the four.
- **`kind` is the first field of `final_answer`**, so that the model chooses before it writes. The order is stated with `@JsonPropertyOrder`, because Spring AI sorts the fields by name otherwise.
- **`final_answer` keeps its name.** AG-T9 asks for a new version of a tool whose schema changes. This tool has no caller but the run that gets its definition, with the prompt of the same build, so no caller can hold the old one. The eval set runs against the new schema.
- **A saved eval run holds the kind**, so that a person can check it. No eval case grades it yet.
- **A not-found answer has no kind.** It only names what is missing.
- **Code checks that a kind is given, not that the details fit it.** Whether they do is a matter of meaning. The kind in the trace lets the evals look at it later.
- **An explanation keeps error codes and commands.** It leaves out the names of files, classes, methods and settings. An error code or a command is what people see or type, also those who do not read code.
- **The kind goes to the trace only when the answer is posted as one**, as an attribute of the run with four possible values. It holds no text of the question or the answer.

## Risks

- [The model takes "explanation" where a developer wanted the file] → the question can ask for the code details, and a follow-up in the thread gets them.
