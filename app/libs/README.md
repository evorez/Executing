# Vendored unit-test libraries

These jars keep `./gradlew testDebugUnitTest` reproducible without network access:

- `junit-4.13.2.jar` — compiled from the JUnit 4 `r4.13.2` source tree
  (<https://github.com/junit-team/junit4/tree/r4.13.2>), EPL 1.0.
- `hamcrest-core-1.3.jar` — the Hamcrest 1.3 binary shipped in that same
  JUnit source tree, BSD 3-Clause.

License texts are included beside the jars. No application (APK) code depends
on these libraries; they are used only by local JVM unit tests.
