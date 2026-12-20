# Security

Hearth is distributed only through the GitHub Releases page of this repository. Every release has a `.sha256` file; check your download against it.

## Reporting a problem
Please do not open a public issue for a security problem. Use **Security, Report a vulnerability** on this repository (GitHub private reporting). Include the Hearth version, what you found and how to reproduce it. You will get an answer as soon as possible.

## What Hearth does and does not do
- No account, analytics or tracking. The network is used for artwork lookups, update checks and emulator downloads you ask for.
- Launch commands are turned into Android intents. Nothing runs through a shell.
- Launch profiles from the internet are never applied without showing what they start and asking first.
- Other apps on the device can read Hearth's theme colours and which button confirms, so Cauldron and Ember can match it. They cannot change anything, and nothing else is shared.
- API keys stay in the app's private storage and are left out of backups unless you turn that on.
- Hearth asks for broad permissions on purpose: All files access, query all packages, install and delete packages. Each is needed for finding ROMs and emulators and for installing or removing emulators you choose.
