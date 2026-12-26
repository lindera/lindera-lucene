# Build

The build needs a JDK, 21 or later. The Maven Wrapper, `mvnw`, downloads Maven.

```shell
./mvnw verify
```

This compiles the library, runs the tests, and makes the jar in `target/`. The compiler fails on any warning.

| Command | With make | What it does |
| --- | --- | --- |
| `./mvnw verify` | `make test` | Builds the library, and runs the tests |
| `./mvnw spotless:apply` | `make format` | Formats the Java sources with google-java-format |
| `./mvnw spotless:check` | `make lint` | Fails when the format would change a file |
| `./mvnw javadoc:javadoc` | `make lint` | Makes the Javadoc in `target/reports/apidocs/`, and fails on any warning |
| `./mvnw clean` | `make clean` | Removes `target/` |

google-java-format 2.0.0 needs Java 21 or later too, so one JDK does all of these.

## Dependencies

The versions of Lindera and Lucene are the properties `lindera.version` and `lucene.version` of `pom.xml`. Dependabot opens a pull request for a new version of a dependency or of a plugin, except for Lindera, whose new version is a [release](release.md) of lindera-lucene.
