# Writing tests

- `Verify` works only inside `Then`.
- `1 isEqualTo 1L` fails, and the message names both types. Give the expected value the type of the actual one.
- The tests of Khaos Test itself use JUnit Jupiter, and run specifications in JUnit's `EngineTestKit`. Those are local or abstract
  classes, so that the discovery of the classpath does not find them.
- Khaos Test runs on the JVM only. Tests for other targets of Kotlin Multiplatform, and those that need a runner of their own
  such as Robolectric, use something else.
- Modules that test Compose may have to switch parallel off, as Compose and Skia keep state per process. Two specifications that load
  Skia's classes at the same time can wait for each other forever.
