# The engine

- Khaos Test and PhxTest, its counterpart in C#, offer the same. Look at PhxTest and PhxValidation before you add or change something, and
  use the same names and messages.
- Many projects build against the newest main. Before a change that can fail tests which pass, run theirs against it.
- Specifications run on threads of the engine's own, not on `Dispatchers.Default`. Scenarios block their thread, and would take
  the threads of the code that they test.
- Gradle assigns output to the test that the writing thread executes, and loses what is written after it ended. So a scenario's
  log is flushed before it is reported as finished, and by the same thread. A lock that suspends would continue on another one.
- As the logs of parallel specifications alternate, `BufferedLogContext` repeats the headings when another one wrote in between.
- JUnit removes containers without tests after the discovery. A feature that could not be built stays because it says that
  it `mayRegisterTests`. Gradle reports it as `initializationError`, and a failed `SetUpFeature` as `executionError`.
