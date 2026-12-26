# lindera-lucene

[Apache Lucene](https://lucene.apache.org/) analysis components backed by [Lindera](https://github.com/lindera/lindera), a morphological analysis engine for CJK text.

lindera-lucene is a thin layer between Lucene and [lindera-java](https://github.com/lindera/lindera/tree/main/lindera-java) (`dev.lindera:lindera`), the Java binding of Lindera. The segmentation runs in Lindera, so it gives the same tokens as Lindera's other bindings.

| Component | Lucene type | SPI name | Status |
| --- | --- | --- | --- |
| `LinderaTokenizer` | `Tokenizer` | `lindera` | Available |
| `LinderaTokenAttribute` | `Attribute` | — | Available |
| `LinderaCharFilter` | `CharFilter` | — | Planned ([#1](https://github.com/lindera/lindera-lucene/issues/1)) |
| `LinderaTokenFilter` | `TokenFilter` | — | Planned ([#1](https://github.com/lindera/lindera-lucene/issues/1)) |
| `LinderaAnalyzer` | `Analyzer` | — | Planned ([#1](https://github.com/lindera/lindera-lucene/issues/1)) |

## Requirements

- Java 21 or later
- Lucene 10 (built and tested with 10.6.1)
- A platform for which the lindera-java jar carries a native library: Linux (x86_64, aarch64, glibc), macOS (x86_64, aarch64) or Windows (x86_64, aarch64)

On Java 24 and later, enable the native access of lindera-java, or the JVM warns when it loads its native library:

```bash
java --enable-native-access=ALL-UNNAMED ...
```

## Installation

lindera-lucene is not on Maven Central yet. Build it and install it into the local Maven repository:

```bash
./mvnw install
```

Then add it to a project:

```xml
<dependency>
  <groupId>dev.lindera</groupId>
  <artifactId>lindera-lucene</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

It brings `dev.lindera:lindera` 7.4.3 with it.

## Dictionaries

The native library of lindera-java embeds no dictionary: the tokenizer loads a built dictionary from a directory. Prebuilt dictionaries are on the [GitHub Releases](https://github.com/lindera/lindera/releases) of Lindera. For IPADIC:

```bash
curl -LO https://github.com/lindera/lindera/releases/download/v7.4.3/lindera-ipadic-7.4.3.zip
unzip lindera-ipadic-7.4.3.zip -d /path/to
```

The dictionary is then the directory `/path/to/lindera-ipadic`.

## Usage

### With CustomAnalyzer

`LinderaTokenizerFactory` registers the tokenizer under the SPI name `lindera`:

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .build();
```

The arguments of the factory are:

| Argument | Required | Value |
| --- | --- | --- |
| `dictionary` | Yes | The directory of a built Lindera dictionary, or `embedded://<name>` for a dictionary that a native library built from source embeds |
| `userDictionary` | No | A CSV file of words, or a built user dictionary, that adds words to the dictionary |
| `mode` | No | `normal` (the default), or `decompose`, which splits compound words |

The factory loads the dictionaries when it is made, and all the tokenizers it creates share them.

### With the tokenizer itself

`LinderaTokenizer` takes a lindera-java `Tokenizer`, which the caller keeps and closes. One Lindera tokenizer may serve any number of Lucene tokenizers, on any number of threads:

```java
try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic");
    dev.lindera.Tokenizer lindera = dev.lindera.Tokenizer.create(dictionary)) {
  Analyzer analyzer =
      new Analyzer() {
        @Override
        protected TokenStreamComponents createComponents(String fieldName) {
          return new TokenStreamComponents(new LinderaTokenizer(lindera));
        }
      };
  // ...
}
```

A Lindera tokenizer made by a `TokenizerBuilder` with Lindera's own character filters and token filters works too. The positions that its token filters give become the position increments and position lengths of the terms: a gap where a filter removed a token, and more than one position for tokens that a filter merged.

### Token attributes

Each term carries a `LinderaTokenAttribute`, which holds its details from the dictionary (for IPADIC: the part of speech in 4 levels, the conjugation type and form, the base form, the reading and the pronunciation), the ID of its word, and whether the word is unknown.

### Example

`examples/Tokenize.java` analyzes a text with a `CustomAnalyzer` and prints each term with its offsets, position increment and details. After `./mvnw package`, run it with the classpath of the project:

```bash
./mvnw -q dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
java --enable-native-access=ALL-UNNAMED \
  -cp "target/lindera-lucene-0.1.0-SNAPSHOT.jar:$(cat target/classpath.txt)" \
  examples/Tokenize.java /path/to/lindera-ipadic
```

Output:

```text
関西国際空港	0-6	+1	名詞,固有名詞,組織,*,*,*,関西国際空港,カンサイコクサイクウコウ,カンサイコクサイクーコー
限定	6-8	+1	名詞,サ変接続,*,*,*,*,限定,ゲンテイ,ゲンテイ
トートバッグ	8-14	+1	名詞,一般,*,*,*,*,*,*,*
```

A second argument is the text:

```bash
java --enable-native-access=ALL-UNNAMED \
  -cp "target/lindera-lucene-0.1.0-SNAPSHOT.jar:$(cat target/classpath.txt)" \
  examples/Tokenize.java /path/to/lindera-ipadic 東京都に住む
```

```text
東京	0-2	+1	名詞,固有名詞,地域,一般,*,*,東京,トウキョウ,トーキョー
都	2-3	+1	名詞,接尾,地域,*,*,*,都,ト,ト
に	3-4	+1	助詞,格助詞,一般,*,*,*,に,ニ,ニ
住む	4-6	+1	動詞,自立,*,*,五段・マ行,基本形,住む,スム,スム
```

On Windows, the separator of the classpath is `;`.

## Development

```bash
./mvnw verify            # build and test
./mvnw spotless:apply    # format the Java sources (google-java-format)
./mvnw spotless:check    # fail if the format would change a file
./mvnw javadoc:javadoc   # build the Javadoc, failing on warnings
```

The tests download `lindera-ipadic-7.4.3.zip` from the GitHub Releases of Lindera, check its SHA-256, and unpack it under `target/dictionaries/`. The download is cached in the local Maven repository.

## License

Apache License 2.0. See [LICENSE](LICENSE).
