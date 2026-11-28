# Security Policy

## Supported versions

Only the latest release receives fixes.

## Reporting a vulnerability

Please **do not** open a public issue for security problems. Instead, use GitHub's private reporting:
**[Report a vulnerability](https://github.com/itsmfz/fantasy-scorebug/security/advisories/new)**.

Include what you found, how to reproduce it, and the impact you expect. You should hear back within a week. Once a fix is released you'll be credited in the release notes unless you prefer otherwise.

## What's in scope

Fantasy Scorebug has a deliberately small attack surface:

- It stores **no credentials**. It reads Sleeper's public, read-only API by username, and ESPN's public scoreboard.
- It only makes **HTTPS** requests, and only loads images from `sleepercdn.com`.
- User input (username, league ID, season) and IDs from API responses are validated before use in URLs.
- The overlay windows are not focusable or touchable, so they can't capture input.
- The optional accessibility service only reacts to the remote buttons the user assigns and never stores or transmits key presses.
- The setup screen accepts launch extras (username, league ID, season, start). Other apps on the TV could set these values. That's an accepted, low-impact trade-off for adb setup; it never exposes data.

Reports about any of these guarantees failing are especially welcome.
