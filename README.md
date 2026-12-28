# lindera-lucene

[Apache Lucene](https://lucene.apache.org/) analysis components backed by [Lindera](https://github.com/lindera/lindera), a morphological analysis engine for CJK text. `LinderaTokenizer` splits a text into words with a dictionary of Lindera, for Japanese, Korean or Chinese; `LinderaCharFilter` and `LinderaTokenFilter` run the filters of Lindera; and `LinderaJapaneseAnalyzer` analyzes Japanese text for searching.

## Documentation

The documentation is at <https://lindera.github.io/lindera-lucene/>, and in Japanese at <https://lindera.github.io/lindera-lucene/ja/>.

| Page | Contents |
| --- | --- |
| [Installation](https://lindera.github.io/lindera-lucene/guide/installation.html) | The dependency, the dictionaries, and the native access |
| [Quick Start](https://lindera.github.io/lindera-lucene/guide/quickstart.html) | A program that analyzes a text, with its output |
| [Tokenizer](https://lindera.github.io/lindera-lucene/guide/tokenizer.html) | The arguments, user dictionaries, the filters of Lindera, and the attributes of a term |
| [Filters](https://lindera.github.io/lindera-lucene/guide/filters.html) | The character filters and the token filters of Lindera, as components of Lucene |
| [Analyzer](https://lindera.github.io/lindera-lucene/guide/analyzer.html) | The analyzer for Japanese, and its settings |
| [Search](https://lindera.github.io/lindera-lucene/guide/search.html) | Programs that index and search Japanese, Korean and Chinese text |
| [Troubleshooting](https://lindera.github.io/lindera-lucene/guide/troubleshooting.html) | The errors, and the warning of Java 24 and later |
| [Developer Guide](https://lindera.github.io/lindera-lucene/development/build.html) | The build, the tests, the documentation and the release |

## Usage

lindera-lucene needs Java 21 or later and Lucene 10. Add the dependency:

```xml
<dependency>
  <groupId>dev.lindera</groupId>
  <artifactId>lindera-lucene</artifactId>
  <version>7.4.3</version>
</dependency>
```

7.4.3 is the first version for Maven Central. Until [Maven Central](https://central.sonatype.com/artifact/dev.lindera/lindera-lucene) has it, install it from the source with `./mvnw install -DskipTests`.

Get a built dictionary from the [releases of Lindera](https://github.com/lindera/lindera/releases), IPADIC here:

```shell
curl -LO https://github.com/lindera/lindera/releases/download/v7.4.3/lindera-ipadic-7.4.3.zip
unzip lindera-ipadic-7.4.3.zip -d /path/to
```

Then name the tokenizer, `lindera`, in an analyzer:

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .build();
```

It splits 関西国際空港限定トートバッグ into 関西国際空港, 限定 and トートバッグ.

To search Japanese text, `LinderaJapaneseAnalyzer` is ready to use:

```java
Analyzer analyzer;
try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic")) {
  analyzer = new LinderaJapaneseAnalyzer(dictionary);
}
```

It also splits compound words, makes inflected words their base form, and removes the particles.

## License

lindera-lucene is released under the [Apache License 2.0](LICENSE). Each dictionary has a license of its own.
