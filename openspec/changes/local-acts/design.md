## Context

`CorpusFolderAdapter` reads `manifest.json` and the acts' files from one folder, checks each file's SHA-256 and hashes the manifest and the parsers' versions. A changed hash replaces what is stored. ADR-0007 decides that an act whose terms allow only a personal copy stays on the owner's machine.

## Goals / Non-Goals

**Goals:** hold such an act where its file is, never fail where it is not, and make it hard to publish it by mistake.

**Non-Goals:** a real local act and its parser (#391, #392); evals on a local act (same issues); a refusal of a question that names an act not present (it is an unknown act, as before).

## Decisions

**A folder of its own beside `corpus`, not inside it.** The image copies `corpus`, so a file outside it cannot get in even if the ignore rule were lost. The setting is `regulation.corpus.local-directory`, `REGULATION_LOCAL_CORPUS_DIR`, by default `corpus-local`.

**Every entry of the manifest says `"local": true` or `false`.** Left out, the manifest is refused, like any other field. A default would let a private act pass for a committed one.

**Only a missing file is excused.** A file that is there but cannot be read, or differs from its hash, stops the start.

**The hash gets a line for each local act that is present.** Without one, it is what it was, so nothing changes for anybody who has no local file, apart from the manifest's new field.

**Which acts are local is not stored.** It is read once, at the start. The list of acts takes what is held from the database and the rest from the manifest: held and local, or local and not held. So the database needs no change, and the list says what this agent can answer from, not what lies in the folder at the moment.

**Tests and reports never look into the owner's folder.** Every test, report, eval and recording is pointed at a local folder that does not exist. The checks therefore give the same result on every machine.

**The check of committed files looks for addresses and pinpoints.** `key:` followed by a place, and the short name followed by the format's sign ("Chime Charter Art."). It covers `evals`, the recordings, the script that draws the pictures and the picture descriptions in the README; the pictures themselves hold no text that can be searched. A text copied without either cannot be found without the file, and the README says so.

**git and Docker are asked, not trusted.** A test runs `git check-ignore` on a file in the folder, and `git ls-files` to see that none was added by force. The image build is tested by the rule in `.dockerignore`, as for `node_modules`; that the rule works is tried once by hand.

## Risks / Trade-offs

- [The agent in Compose has no local folder] Started on the same database after one that holds a local act, it replaces what is stored, and the other way round. Each start stores its own acts first, so answers are right, only slower to start. The README says so.
- [The owner's eval key for a local act quotes it] #391 and #392 keep that key in the local folder.
