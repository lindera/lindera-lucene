# Testing

## Run the tests

```shell
./mvnw verify
```

The first run downloads the IPADIC dictionary, `lindera-ipadic-7.4.3.zip`, from the releases of Lindera, checks its SHA-256 against `pom.xml`, and keeps it in the local Maven repository. Each build unpacks it into `target/dictionaries/`.

A single test:

```shell
./mvnw verify -Dtest=TestLinderaTokenizer#testSegments
```

## What the tests check

| File | What it checks |
| --- | --- |
| `TestLinderaTokenizer.java` | The terms, their offsets and positions, with the modes, with a character filter of Lucene, and with token filters of Lindera; the attribute; surrogates; and random texts, with the checks of `BaseTokenStreamTestCase` |
| `TestLinderaTokenizerFactory.java` | The arguments of the factory and their errors, the user dictionary, and the factory by its SPI name and in a `CustomAnalyzer` |

They use the test framework of Lucene, which picks a random seed, locale and time zone for each run. A failure prints a command for Gradle with `-Dtests.seed=<seed>`: add that option to `./mvnw verify` to run the tests with the same seed.

## CI

| Workflow | When | What it runs |
| --- | --- | --- |
| `regression.yml` | On each pull request, and each push to `main` | Format: the format and the Javadoc. Test: `./mvnw verify` on Linux, macOS and Windows, each on x86_64 and on ARM64, with Java 21 and 25. On Windows on ARM64, only with Java 21, as Temurin has no Java 25 for it. The job of Linux on x86_64 with Java 25 runs the example of [Quick Start](../guide/quickstart.md) too |
| `periodic.yml` | Every Sunday | The same, and the tests with the newest JDK on Linux on x86_64 |
| `release.yml` | On a tag | The same as `regression.yml`, before it publishes (see [Release](release.md)) |
| `deploy-docs.yml` | On a change of the documentation | The build of the books (see [Documentation](documentation.md)) |

Each can be started by hand too.
