# Analyzer

`LinderaAnalyzer` is an analyzer for searching Japanese text, ready to use with the IPADIC dictionary. Its steps are those of the `JapaneseAnalyzer` of Lucene, with three differences: it removes no stop words unless you give them; its first step is NFKC, which changes more characters, such as ㍿ into 株式会社; and a punctuation mark leaves a gap in the positions, so that a phrase query does not match across it.

```java
Analyzer analyzer;
try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic")) {
  analyzer = new LinderaAnalyzer(dictionary);
}
```

The analyzer keeps what it needs of the dictionary, which can be closed as soon as the analyzer is made. Close the analyzer when no index uses it any more: it has a native tokenizer.

## What it does

| Step | Filter | Example |
| --- | --- | --- |
| Make the width of letters and katakana the same | `unicode_normalize` of Lindera, with NFKC | Ｌｕｃｅｎｅ → Lucene, ﾎﾃﾙ → ホテル |
| Segment, and split compound words | | 関西国際空港 → 関西 / 国際 / 空港 |
| Make inflected words their base form | `japanese_base_form` of Lindera | 飲ん → 飲む |
| Remove the prolonged sound mark at the end of a katakana word of 4 characters or more | `japanese_katakana_stem` of Lindera | サーバー → サーバ |
| Remove the words of some parts of speech, and the terms that are only punctuation and symbols | One of `LinderaAnalyzer` | で, を, 。, （ |
| Make the letters lower case | `LowerCaseFilter` of Lucene | Lucene → lucene |
| Remove the stop words, if there are any | `StopFilter` of Lucene | |

For 関西国際空港でコーヒーを飲んでいる, the terms are 関西, 国際, 空港, コーヒ, 飲む and いる.

A term that is not analyzed, as that of a prefix query, gets the first step and the lower case.

## Change it

The other constructor takes a user dictionary, or `null` for none, the mode, the parts of speech to remove, and the stop words:

```java
Analyzer analyzer =
    new LinderaAnalyzer(
        dictionary,
        null,
        Mode.DECOMPOSE,
        LinderaAnalyzer.getDefaultStopTags(),
        new CharArraySet(List.of("いる"), false));
```

The same text then gives no いる. The stop words are compared with the terms of the index, which are in their base form, in lower case, and with no prolonged sound mark at the end.

The tags of the parts of speech are those of IPADIC. With another dictionary, give its own tags.

For any other change, such as another filter, make the analyzer of [the filters](filters.md) in a `CustomAnalyzer`.

## Limits

The analyzer is made with a `TokenizerBuilder` of lindera-java, which reads the configuration file that the environment variable `LINDERA_CONFIG_FILE` names, and adds its filters. Do not set the variable where a `LinderaAnalyzer` is made: the terms would not be those of an index made without it.

## A program

`examples/Analyze.java` of the repository analyzes a text with `LinderaAnalyzer`, and with a `CustomAnalyzer` that makes the reading of the words the terms:

```java
{{#include ../../../examples/Analyze.java:example}}
```

[Quick Start](quickstart.md) has the commands that build the library and write the classpath. Then:

```shell
java --enable-native-access=ALL-UNNAMED \
  -cp "target/classes:$(cat target/classpath.txt)" \
  examples/Analyze.java target/dictionaries/lindera-ipadic
```

```text
LinderaAnalyzer
  lindera	0-7	+1
  サーバ	8-13	+2
  東京	14-16	+2
  動かす	17-20	+2
CustomAnalyzer
  Lindera	0-7	+1
  ノ	7-8	+1
  サーバー	8-13	+1
  ヲ	13-14	+1
  トウキョウ	14-16	+1
  デ	16-17	+1
  ウゴカシ	17-20	+1
  タ	20-21	+1
```
