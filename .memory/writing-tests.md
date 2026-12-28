# Writing tests

- `Verify` works only inside `Then`.
- `1 isEqualTo 1L` fails, and the message does not say that the types differ. Give the expected value the type of the actual one.
- Khaos Test runs on the JVM only. Tests for other targets of Kotlin Multiplatform, and those that need a runner of their own
  such as Robolectric, use something else.
