# Analyzer

`LinderaJapaneseAnalyzer` is an analyzer for searching Japanese text, ready to use with the IPADIC dictionary. Its steps are those of the `JapaneseAnalyzer` of Lucene, with three differences: it removes no stop words unless you give them; its first step is NFKC, which changes more characters, such as ㍿ into 株式会社; and a punctuation mark leaves a gap in the positions, so that a phrase query does not match across it.

```java
Analyzer analyzer;
try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic")) {
  analyzer = new LinderaJapaneseAnalyzer(dictionary);
}
```

The analyzer keeps what it needs of the dictionary, which can be closed as soon as the analyzer is made. Close the analyzer when no index uses it any more: it has a native tokenizer.

[Search](search.md) has a program that makes an index with it, and searches the index. For Korean and Chinese, it has analyzers made of the filters.

## What it does

| Step | Filter | Example |
| --- | --- | --- |
| Make the width of letters and katakana the same | `unicode_normalize` of Lindera, with NFKC | Ｌｕｃｅｎｅ → Lucene, ﾎﾃﾙ → ホテル |
| Segment, and split compound words | | 関西国際空港 → 関西 / 国際 / 空港 |
| Make inflected words their base form | `japanese_base_form` of Lindera | 飲ん → 飲む |
| Remove the prolonged sound mark at the end of a katakana word of 4 characters or more | `japanese_katakana_stem` of Lindera | サーバー → サーバ |
| Remove the words of some parts of speech | One of `LinderaJapaneseAnalyzer`, for `japanese_stop_tags` of Lindera | で, を |
| Remove the terms that are only punctuation and symbols | `LinderaPunctuationFilter` | 。, （ |
| Make the letters lower case | `LowerCaseFilter` of Lucene | Lucene → lucene |
| Remove the stop words, if there are any | `StopFilter` of Lucene | |

For 関西国際空港でコーヒーを飲んでいる, the terms are 関西, 国際, 空港, コーヒ, 飲む and いる.

A term that is not analyzed, as that of a prefix query, gets the first step and the lower case.

## Change it

The other constructor takes a user dictionary, or `null` for none, the mode, the parts of speech to remove, and the stop words:

```java
Analyzer analyzer =
    new LinderaJapaneseAnalyzer(
        dictionary,
        null,
        Mode.DECOMPOSE,
        LinderaJapaneseAnalyzer.getDefaultStopTags(),
        new CharArraySet(List.of("いる"), false));
```

The same text then gives no いる. The stop words are compared with the terms of the index, which are in their base form, in lower case, and with no prolonged sound mark at the end.

The tags of the parts of speech are those of IPADIC. With another dictionary, give its own tags.

For any other change, make the analyzer of [the filters](filters.md). This `CustomAnalyzer` gives the same terms, at the same positions, as `new LinderaJapaneseAnalyzer(dictionary)`:

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .addCharFilter("linderaUnicodeNormalize")
        .withTokenizer(
            "lindera", "dictionary", "/path/to/lindera-ipadic", "mode", "decompose")
        .addTokenFilter("linderaJapaneseBaseForm")
        .addTokenFilter("linderaJapaneseStopTags")
        .addTokenFilter("linderaPunctuation")
        .addTokenFilter("linderaJapaneseKatakanaStem")
        .addTokenFilter("lowercase")
        .build();
```

Add, remove or replace a line to change a step. For example, without `linderaJapaneseKatakanaStem`, コーヒー stays as it is.

Two things differ. `LinderaJapaneseAnalyzer` is faster, as it makes [one call](filters.md#many-filters) of the native library for all the steps of Lindera. And the offsets can differ for a character that NFKC makes several words of, such as ㍿: see [Limits](filters.md#limits).
