# lindera-lucene

[日本語](https://lindera.github.io/lindera-lucene/ja/)

lindera-lucene gives [Apache Lucene](https://lucene.apache.org/) analysis components that tokenize text with [Lindera](https://github.com/lindera/lindera), a morphological analyzer for Japanese, Korean, and Chinese. It is a thin layer between Lucene and lindera-java (`dev.lindera:lindera`), the Java binding of Lindera: the segmentation runs in Lindera, with the dictionaries of Lindera.

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .build();
```

## Components

| Component | Type of Lucene | SPI name | What it does |
| --- | --- | --- | --- |
| `LinderaTokenizer` | `Tokenizer` | `lindera` | Splits a text into words with a dictionary of Lindera |
| `LinderaCharFilter` | `CharFilter` | `lindera`, and [a name for each filter](guide/filters.md#the-names), such as `linderaUnicodeNormalize` | Runs a character filter of Lindera |
| `LinderaTokenFilter` | `TokenFilter` | `lindera`, and a name for each filter, such as `linderaJapaneseBaseForm` | Runs a token filter of Lindera |
| `LinderaPunctuationFilter` | `TokenFilter` | `linderaPunctuation` | Removes the terms that are only punctuation and symbols |
| `LinderaJapaneseAnalyzer` | `Analyzer` | None | Analyzes Japanese text for searching, with an IPADIC dictionary |
| `LinderaKoreanAnalyzer` | `Analyzer` | None | Analyzes Korean text for searching, with a ko-dic dictionary |
| `LinderaChineseAnalyzer` | `Analyzer` | None | Analyzes Chinese text for searching, with a CC-CEDICT or a Jieba dictionary |
| `LinderaTokenAttribute` | `Attribute` | None | Has the details of a term in the dictionary |

## What it runs with

| | Supported |
| --- | --- |
| Java | 21 or later. CI tests 21 and 25, and the newest release every week |
| Lucene | 10, built and tested with 10.6.1 |
| Lindera | 7.5.0 |
| Platforms | Linux (glibc), macOS, and Windows, each on x86_64 and ARM64: those for which the jar of lindera-java has a native library |

## Where to go

| You want to | Read |
| --- | --- |
| Add the library to a project, and get a dictionary | [Installation](guide/installation.md) |
| Analyze a text | [Quick Start](guide/quickstart.md) |
| Split compound words, add words, or read the part of speech of a term | [Tokenizer](guide/tokenizer.md) |
| Normalize the characters, or change and remove terms, with the filters of Lindera | [Filters](guide/filters.md) |
| Analyze Japanese, Korean or Chinese text with an analyzer that is ready to use | [Analyzer](guide/analyzer.md) |
| Make an index of Japanese, Korean or Chinese text, and search it | [Search](guide/search.md) |
| Know what an error or a warning means | [Troubleshooting](guide/troubleshooting.md) |
| Change the library itself | [Build](development/build.md), the first page of the developer guide |

## License

lindera-lucene is released under the [Apache License 2.0](https://github.com/lindera/lindera-lucene/blob/main/LICENSE). Each dictionary has a license of its own.
