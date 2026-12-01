# Contributing

Thank you for helping with vCats. This page explains how to build the project,
run the tests and send a change.

## Set up

You need **JDK 22 or later**, **Maven 3.9 or later** and **ffmpeg**.

```bash
git clone https://github.com/liukseek/vCats.git
cd vCats
mvn clean package
java -jar target/vcats-1.1.0.jar
```

`mvn test` runs the unit tests. They need no receiver and no network beyond
the local machine.

## Making a change

1. Fork the repository and create a branch from `main`, named after the change
   (`fix-help-parsing`, `docs-linux-guide`).
2. Keep each pull request to one topic and one commit where you can.
3. Write the commit title as `type: summary`, in the present tense. The types
   used so far are `fix`, `feat`, `perf`, `docs`, `build`, `ci`, `test` and `refactor`. The
   body says what changed and why.
4. Run `mvn clean package` before you push. A pull request should leave all tests green.
5. Open the pull request against `main` and describe what you tried, on which
   system and with which receiver.

## What to include

- **A test** for new behaviour or a fixed bug when it can be tested without a receiver.
  The existing tests show how: fake channels for the protocol, plain data for parsers.
- **Documentation** when an option, a default or a requirement changes: the README
  options tables, the guides in `docs/`, and `CHANGELOG.md`.
- **A note about what you could not test.** A lot of this project depends on the
  receiver and the operating system. Say so when a change was only checked on one of them.

## Code style

- Java 22, four spaces, the line length and layout of the surrounding code.
- Comments and messages in English.
- Messages for the user go through `Log` with the right level: `info` for progress,
  `warn` for something that failed but does not stop the share, `error` when the
  share cannot continue.
- Platform-specific capture lives in separate small programs under
  `src/main/native/` or behind `java.lang.foreign`, so that the rest of the code
  stays portable.

## Reports about receivers

The protocol is reconstructed, not documented (see [docs/protocol.md](docs/protocol.md)).
If you try vCats on another receiver or firmware, an issue with the receiver name, the
`cast transport:` line of the log and what worked or not is very useful. Please add what
you learn about ports and audio formats to `docs/protocol.md`.

## License

By contributing you agree that your work is released under the MIT License of this project.
