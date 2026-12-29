# Testing

## Run the tests

```shell
./mvnw verify
```

The first run downloads three dictionaries from the releases of Lindera, IPADIC (`lindera-ipadic-7.5.0.zip`), ko-dic (`lindera-ko-dic-7.5.0.zip`) and CC-CEDICT (`lindera-cc-cedict-7.5.0.zip`), and the model of the dependencies for IPADIC (`lindera-dependency-ipadic-7.5.0.zip`), checks their SHA-256 against `pom.xml`, and keeps them in the local Maven repository. Each build unpacks them into `target/dictionaries/`.

A single test:

```shell
./mvnw verify -Dtest=TestLinderaTokenizer#testSegments
```

## What the tests check

| File | What it checks |
| --- | --- |
| `TestLinderaTokenizer.java` | The terms, their offsets and positions, with the modes, with a character filter of Lucene, and with token filters of Lindera; the attribute; surrogates; and random texts, with the checks of `BaseTokenStreamTestCase` |
| `TestLinderaTokenizerFactory.java` | The arguments of the factory and their errors, the user dictionary, and the factory by its SPI name and in a `CustomAnalyzer` |
| `TestLinderaCharFilter.java` | The text and the offsets of each character filter of Lindera, also with a character filter of Lucene before and after |
| `TestLinderaTokenFilter.java` | That each token filter after the tokenizer gives what it gives inside the tokenizer; the positions of tokens that are removed, joined, split and stacked; filters of Lucene before it; the two filters of the dependencies; and the error without a dictionary |
| `TestLinderaCharFilterFactory.java`, `TestLinderaTokenFilterFactory.java` | The arguments of the factories and their errors, and the factories by their SPI name and in a `CustomAnalyzer`, for Japanese, Korean and Chinese |
| `TestLinderaNamedFactories.java` | That each name gives what `lindera` gives with the same arguments, that no name is without a test, the files of the parts of speech, what `linderaKoreanNormalize` makes of each character, and the errors |
| `TestLinderaPunctuationFilter.java` | The characters that it removes, and the positions, also at the end |
| `LinderaAnalyzerTestCase.java` | The tests that the analyzers of all languages have: that the terms are those of a `CustomAnalyzer` with the same steps, phrases across removed words, `close`, and random texts |
| `TestLinderaJapaneseAnalyzer.java`, `TestLinderaKoreanAnalyzer.java`, `TestLinderaChineseAnalyzer.java` | The terms by default and with each setting, and the terms of `normalize`. For Japanese, also with a configuration file in the environment |

They use the test framework of Lucene, which picks a random seed, locale and time zone for each run. A failure prints a command for Gradle with `-Dtests.seed=<seed>`: add that option to `./mvnw verify` to run the tests with the same seed.

## CI

| Workflow | When | What it runs |
| --- | --- | --- |
| `regression.yml` | On each pull request, and each push to `main` | Format: the format and the Javadoc. Test: `./mvnw verify` on Linux, macOS and Windows, each on x86_64 and on ARM64, with Java 21 and 25. On Windows on ARM64, only with Java 21, as Temurin has no Java 25 for it. The job of Linux on x86_64 with Java 25 runs the examples of [Quick Start](../guide/quickstart.md) and [Search](../guide/search.md) too |
| `periodic.yml` | Every Sunday | The same, and the tests with the newest JDK on Linux on x86_64 |
| `release.yml` | On a tag | The same as `regression.yml`, before it publishes (see [Release](release.md)) |
| `deploy-docs.yml` | On a change of the documentation | The build of the books (see [Documentation](documentation.md)) |

Each can be started by hand too.
