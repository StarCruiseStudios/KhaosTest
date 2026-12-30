# Khaos Test

A test framework for Kotlin. The [README](README.md) describes how to write tests and how other projects include it.
`./gradlew build` builds and tests it.
The icon, `assets/khaos.svg`, is the same file in the Khaos repository. Change them together.

## Memory

The folder `.memory` has notes on what you need to know to work here and cannot see in the code, the README or the docs.
They belong to the repository, for everyone who works in it.

**Read** a note before you work on its subject:

| Note | Read it before you |
| --- | --- |
| [writing-tests.md](.memory/writing-tests.md) | write tests with Khaos Test, or change how it verifies |
| [engine.md](.memory/engine.md) | change the engine, or add something to the framework |

**Update** them in the same commit as your work, without being asked:

- If your change makes a note wrong, correct it, or delete what no longer applies.
- If you learned something that the next one would have to find out again, add it: a decision and its reason, a trap, or what a tool or a system needs.
- Keep one file for each subject. For a new file, add a line to the table above that says when to read it.
- Write what is true now, briefly. Leave out progress, history, open tasks, and what the code, the README or the docs already say.
- Never write secrets or personal details.

Save what you learn about this repository here, and not only in a memory of your own, which others cannot read.
