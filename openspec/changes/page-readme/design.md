# Design: the README shows the page and how to work on it

## Decisions

- **The development server passes `/v1` on, and nothing else.** Without a setting it asks the agent of the local stack, `http://localhost:8083`. `-Pagent=<address>` names another one. The setting has a file of its own, because the component tests read `vite.config.ts`: with it there, an unprepared call would reach the agent of the local stack, which may have a key.
- **The free agent is the browser tests' launcher.** It refuses to start when it finds a provider key, so nobody pays by mistake. Its scripted model has no replies of its own, so a flag gives it a sample: read a provision, then cite it. The browser tests leave the flag out, because they count calls that no test has scripted.
- **One browser test loads the page from the development server,** although the testing standard says to load the built files. That server is what this test is about; every other test still opens the built page.
- **Each line of `web.gradle` that pins pnpm holds the release's tag and the checksum of one platform.** Renovate finds the file with the old checksum in the old release, and takes the checksum of the same file in the new one. For that it needs both on one line.
- **Node and the packages need no setting.** Renovate reads them from `package.json`, `devEngines.runtime` included; the Dependency Dashboard lists them.
- **The settings are checked in two ways:** with Renovate's own validator, and with a dry run on this checkout that shows what Renovate finds. Neither goes into `make fast`, because Renovate is a large download for a file that rarely changes.
