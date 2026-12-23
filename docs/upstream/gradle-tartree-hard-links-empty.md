# Gradle: `tarTree` unpacks a hard link as an empty file, without a warning

## Summary

A tar archive can store a file once and list its other names as hard links. `tarTree` gives each such name a file of 0 bytes. The build succeeds and says nothing, so the damage shows only when something reads the file.

## Versions

| Part | Version |
| --- | --- |
| Gradle | 9.9.4 |
| Java running Gradle | 23.0.1 |
| System | macOS, arm64 |

## What the input is

Any tar with a hard-link entry (type `1`), which GNU tar and bsdtar write for two names of one file. We met it in pnpm's release archives, for example `pnpm-darwin-arm64.tar.gz` of version 12.30.1.

## What the library does with it

| | Expected | Actual |
| --- | --- | --- |
| Name that is a hard link | The content of the file it points to, or an error | A file of 0 bytes |
| Output of the build | A warning if it cannot do this | Nothing |

We saw the result and did not read Gradle's source.

## How to reproduce

```
mkdir in && echo '{"a":1}' > in/first.json && ln in/first.json in/second.json
tar -czf a.tgz -C in .
```

```groovy
tasks.register('unpack', Copy) { from tarTree('a.tgz'); into 'out' }
```

After `gradle unpack`, `out/first.json` has 8 bytes and `out/second.json` has 0.

## Impact

A tool unpacked this way can be damaged without anyone noticing. A checksum of the archive does not help, since the archive is intact.

## Suggested fix

Copy the content of the file the entry points to, or fail and name the entry.

## Workaround in use

`agents/regulation/web.gradle` runs the system's `tar` instead. Rejected: repairing the empty files afterwards, which needs a list of them. No test covers it; after the change no `package.json` in the unpacked pnpm was empty.

## Not covered

Symbolic links, zip archives, and other versions of Gradle were not tried. We searched Gradle's issues for "tarTree hard link" and found none.
