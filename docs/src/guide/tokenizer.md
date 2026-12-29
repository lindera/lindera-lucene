# Tokenizer

## With a factory

`LinderaTokenizerFactory` has the SPI name `lindera`, by which `CustomAnalyzer` finds it. Its arguments are:

| Argument | Required | Value |
| --- | --- | --- |
| `dictionary` | Yes | The directory of a built dictionary of Lindera, or `embedded://<name>` for a dictionary that a native library built from source embeds |
| `userDictionary` | No | A CSV file of words, or a built user dictionary, that adds words to the dictionary |
| `mode` | No | `normal`, the default, or `decompose`, which splits compound words |

The factory loads the dictionaries when it is made, and all the tokenizers that it creates share them. The paths are those of files: the factory does not look for them with the `ResourceLoader` of Lucene.

### Split compound words

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic", "mode", "decompose")
        .build();
```

| Mode | 関西国際空港限定トートバッグ |
| --- | --- |
| `normal` | 関西国際空港 / 限定 / トートバッグ |
| `decompose` | 関西 / 国際 / 空港 / 限定 / トートバッグ |

### Add words

A line of the CSV file is a word, its part of speech and its reading. This is a `user.csv` of one word:

```text
トートバッグ限定,カスタム名詞,トートバッグゲンテイ
```

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer(
            "lindera",
            "dictionary", "/path/to/lindera-ipadic",
            "userDictionary", "/path/to/user.csv")
        .build();
```

| User dictionary | トートバッグ限定販売 |
| --- | --- |
| None | トートバッグ / 限定 / 販売 |
| `user.csv` | トートバッグ限定 / 販売 |

## With a Lindera tokenizer

`LinderaTokenizer` takes a tokenizer of lindera-java, which the caller keeps, and closes when no analyzer uses it any more. One Lindera tokenizer may serve any number of Lucene tokenizers, on any number of threads:

```java
dev.lindera.Tokenizer lindera =
    new TokenizerBuilder().setDictionary("/path/to/lindera-ipadic").build();
Analyzer analyzer =
    new Analyzer() {
      @Override
      protected TokenStreamComponents createComponents(String fieldName) {
        return new TokenStreamComponents(new LinderaTokenizer(lindera));
      }
    };
```

A [`LinderaTokenFilter`](filters.md) after the tokenizer needs the dictionary too. For it, give the `Dictionary` that the Lindera tokenizer was made with: `new LinderaTokenizer(lindera, dictionary)`.

### Filters of Lindera

A `TokenizerBuilder` can add the character filters and the token filters of Lindera, which then run inside the tokenizer. For many filters, this is faster than [one component of Lucene for each](filters.md#many-filters). This one removes the case particles:

```java
dev.lindera.Tokenizer lindera =
    new TokenizerBuilder()
        .setDictionary("/path/to/lindera-ipadic")
        .appendTokenFilter("japanese_stop_tags", Map.of("tags", List.of("助詞,格助詞,一般")))
        .build();
```

The positions that the token filters give become the position increments and the position lengths of the terms. For 東京都に住む, the particle に leaves a gap, so that a phrase query does not match across it:

| Term | Offsets | Position increment |
| --- | --- | --- |
| 東京 | 0-2 | 1 |
| 都 | 2-3 | 1 |
| 住む | 4-6 | 2 |

At the end of a text, the tokenizer does not know of the tokens that a filter inside it removed, so they leave no gap before the next value of the field. A [`LinderaTokenFilter`](filters.md) after the tokenizer leaves it.

`new TokenizerBuilder()` also adds the filters of the configuration file that the environment variable `LINDERA_CONFIG_FILE` names. An index and its searches need the same filters, so where the variable may be set, start with `TokenizerBuilder.fromConfig(Map.of())`, which does not read it. The factories and [`LinderaJapaneseAnalyzer`](analyzer.md) do not read it either.

The [documentation of Lindera](https://lindera.github.io/lindera/) describes the filters and their arguments.

## The attributes of a term

| Attribute | Value |
| --- | --- |
| `CharTermAttribute` | The surface of the token |
| `OffsetAttribute` | The place of the token in the original text, before the character filters of Lucene, in UTF-16 code units |
| `PositionIncrementAttribute`, `PositionLengthAttribute` | From the positions that Lindera gives |
| `LinderaTokenAttribute` | The details of the word in the dictionary, its ID, and whether the dictionary lacks it; and the dictionary, when the tokenizer was made with it |

For IPADIC, the details are the part of speech in four levels, the type and the form of the conjugation, the base form, the reading, and the pronunciation:

```java
LinderaTokenAttribute token = stream.addAttribute(LinderaTokenAttribute.class);
// After incrementToken():
String partOfSpeech = token.getDetails().get(0);
boolean unknown = token.isUnknown();
```

## Limits

- The tokenizer reads the whole input into memory before the first term.
- Spaces make no terms.
- A surrogate without its pair, which is not a character, is analyzed as U+FFFD. The offsets do not change.
