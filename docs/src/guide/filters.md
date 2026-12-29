# Filters

Lindera has filters of its own: character filters, which change a text before the segmentation, and token filters, which change, join, split or remove the tokens. `LinderaCharFilter` and `LinderaTokenFilter` run any of them as a component of Lucene.

## With a factory

`LinderaCharFilterFactory` and `LinderaTokenFilterFactory` have the SPI name `lindera`, and the same arguments:

| Argument | Required | Value |
| --- | --- | --- |
| `kind` | Yes | The name of the filter in Lindera, such as `unicode_normalize` or `japanese_base_form` |
| `args` | No | The arguments of the filter, a JSON object. Some filters need them |

A factory of Lucene takes only strings, so the arguments are JSON. A text block of Java needs no escapes in it:

```java
String nfkc =
    """
    {"kind": "nfkc"}
    """;
String particles =
    """
    {"tags": ["助詞,格助詞,一般"]}
    """;
Analyzer analyzer =
    CustomAnalyzer.builder()
        .addCharFilter("lindera", "kind", "unicode_normalize", "args", nfkc)
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .addTokenFilter("lindera", "kind", "japanese_base_form")
        .addTokenFilter("lindera", "kind", "japanese_stop_tags", "args", particles)
        .build();
```

For ﾎﾃﾙに泊まった, it gives:

| Term | Offsets | Position increment | What the filters did |
| --- | --- | --- | --- |
| ホテル | 0-3 | 1 | `unicode_normalize` made the half-width katakana full-width |
| 泊まる | 4-7 | 2 | `japanese_base_form` made 泊まっ its base form. `japanese_stop_tags` removed the particle に before it, which leaves a gap |
| た | 7-8 | 1 | |

The [filters reference of Lindera](https://lindera.github.io/lindera/lindera-analysis/filters.html) has the names of the filters and their arguments.

## With a filter of lindera-java

The constructors take a filter of lindera-java, whose arguments can be a `Map` in place of JSON. It is one that the caller keeps, and closes when no analyzer uses it any more. One Lindera filter may serve any number of Lucene filters, on any number of threads.

`LinderaTokenFilter` needs the dictionary of the tokens, which it takes from the tokenizer: make the `LinderaTokenizer` with its dictionary.

```java
Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic");
dev.lindera.Tokenizer lindera = dev.lindera.Tokenizer.create(dictionary);
dev.lindera.TokenFilter particles =
    dev.lindera.TokenFilter.create(
        "japanese_stop_tags", Map.of("tags", List.of("助詞,格助詞,一般")));
Analyzer analyzer =
    new Analyzer() {
      @Override
      protected TokenStreamComponents createComponents(String fieldName) {
        LinderaTokenizer source = new LinderaTokenizer(lindera, dictionary);
        return new TokenStreamComponents(source, new LinderaTokenFilter(source, particles));
      }
    };
```

## With filters of Lucene

Filters of Lucene may come before, between and after those of Lindera. A Lindera token filter gets the terms, the offsets and the positions as the filters before it left them. A token that a filter of Lucene added, such as a synonym, is an unknown word with no details for Lindera.

A Lindera token filter may join and split tokens, so the attributes that it does not know, such as `KeywordAttribute` and `PayloadAttribute`, are lost. Put the filters that set them after it.

For the lower case, use the `lowercase` filter of Lucene, and not that of Lindera: `Analyzer.normalize`, which prepares the terms of a prefix or a wildcard query, runs the character filters of Lindera, but not its token filters, as they need a dictionary.

## Tokens over other tokens

`korean_decompound` with the mode `mixed` keeps a compound word, and puts its parts at the same place. For 서울특별시에서, with the ko-dic dictionary:

| Term | Offsets | Position increment | Position length |
| --- | --- | --- | --- |
| 서울특별시 | 0-5 | 1 | 3 |
| 서울 | 0-2 | 0 | 1 |
| 특별 | 2-4 | 1 | 1 |
| 시 | 4-5 | 1 | 1 |
| 에서 | 5-7 | 1 | 1 |

An index does not keep the position length. For an analyzer of an index, the mode `discard`, which keeps only the parts, gives exact phrase queries.

## Many filters

Each `LinderaTokenFilter` hands all the tokens of the text to the native library and back. When the filters follow each other with none of Lucene between them, [run them inside the tokenizer](tokenizer.md#filters-of-lindera), which takes one call for all: on one machine, 4 filters over a novel of 100,000 characters took 50 ms inside the tokenizer, and 222 ms one by one.

## Limits

- Both filters read the whole input into memory before the first character or the first term.
- When a character filter writes several characters for one, and the tokenizer splits them, the first terms have an empty range at the start of the character. With NFKC and the mode `decompose`, ㍿ becomes 株式 (0-0) and 会社 (0-1). Lucene does not tell a character filter whether an offset is the start or the end of a term. Inside the tokenizer, both terms have the range 0-1.
- For the same reason, a text that a character filter deletes is in the range of the term before it. When `regex` deletes the tags of `<b>東京</b>都`, 東京 has the range 3-9, with `</b>`, and 都 the range 9-10. The `HTMLStripCharFilter` of Lucene, which is made for tags, gives the same ranges. Inside the tokenizer, 東京 has the range 3-5.
- `japanese_dependency` needs a file with a model, and `japanese_dependency_pair` needs `japanese_dependency` before it. The tests of lindera-lucene do not cover these two.
