# The engine

- Khaos Test and PhxTest, its counterpart in C#, offer the same. Look at PhxTest and PhxValidation before you add or change something, and
  use the same names and messages.
- Many projects build against the newest main. Before a change that can fail tests which pass, run theirs against it.
- JUnit removes containers without tests after the discovery. A feature that could not be built stays because it says that
  it `mayRegisterTests`. Gradle reports it as `initializationError`, and a failed `SetUpFeature` as `executionError`.
