# lindera-lucene

[Apache Lucene](https://lucene.apache.org/) analysis components backed by [Lindera](https://github.com/lindera/lindera), a morphological analysis engine for CJK text. `LinderaTokenizer` splits a text into words with a dictionary of Lindera, for Japanese, Korean or Chinese; the filters of Lindera are filters of Lucene, with names such as `linderaJapaneseBaseForm`; and there is an analyzer for searching text in each of the three languages.

## Documentation

The documentation is at <https://lindera.github.io/lindera-lucene/>, and in Japanese at <https://lindera.github.io/lindera-lucene/ja/>.

| Page | Contents |
| --- | --- |
| [Installation](https://lindera.github.io/lindera-lucene/guide/installation.html) | The dependency, the dictionaries, and the native access |
| [Quick Start](https://lindera.github.io/lindera-lucene/guide/quickstart.html) | A program that analyzes a text, with its output |
| [Tokenizer](https://lindera.github.io/lindera-lucene/guide/tokenizer.html) | The arguments, user dictionaries, the filters of Lindera, and the attributes of a term |
| [Filters](https://lindera.github.io/lindera-lucene/guide/filters.html) | The character filters and the token filters of Lindera, as components of Lucene |
| [Analyzer](https://lindera.github.io/lindera-lucene/guide/analyzer.html) | The analyzers for Japanese, Korean and Chinese, and their settings |
| [Search](https://lindera.github.io/lindera-lucene/guide/search.html) | Programs that index and search Japanese, Korean and Chinese text |
| [Troubleshooting](https://lindera.github.io/lindera-lucene/guide/troubleshooting.html) | The errors, and the warning of Java 24 and later |
| [Developer Guide](https://lindera.github.io/lindera-lucene/development/build.html) | The build, the tests, the documentation and the release |

## Usage

lindera-lucene needs Java 21 or later and Lucene 10. Add the dependency:

```xml
<dependency>
  <groupId>dev.lindera</groupId>
  <artifactId>lindera-lucene</artifactId>
  <version>7.5.0</version>
</dependency>
```

7.5.0 is the first version for Maven Central. Until [Maven Central](https://central.sonatype.com/artifact/dev.lindera/lindera-lucene) has it, install it from the source with `./mvnw install -DskipTests`.

Get a built dictionary from the [releases of Lindera](https://github.com/lindera/lindera/releases), IPADIC here:

```shell
curl -LO https://github.com/lindera/lindera/releases/download/v7.5.0/lindera-ipadic-7.5.0.zip
unzip lindera-ipadic-7.5.0.zip -d /path/to
```

Then name the tokenizer, `lindera`, in an analyzer:

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .build();
```

It splits 関西国際空港限定トートバッグ into 関西国際空港, 限定 and トートバッグ.

To search Japanese, Korean or Chinese text, `LinderaJapaneseAnalyzer`, `LinderaKoreanAnalyzer` and `LinderaChineseAnalyzer` are ready to use with a dictionary:

```java
Analyzer analyzer;
try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic")) {
  analyzer = new LinderaJapaneseAnalyzer(dictionary);
}
```

The one for Japanese also splits compound words, makes inflected words their base form, and removes the particles.

To choose the steps, name the filters:

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .addCharFilter("linderaUnicodeNormalize")
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .addTokenFilter("linderaJapaneseBaseForm")
        .addTokenFilter("linderaJapaneseStopTags")
        .addTokenFilter("linderaPunctuation")
        .addTokenFilter("lowercase")
        .build();
```

## License

lindera-lucene is released under the [Apache License 2.0](LICENSE). Each dictionary has a license of its own.
