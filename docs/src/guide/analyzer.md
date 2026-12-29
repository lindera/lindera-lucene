# Analyzer

An analyzer makes the terms of a text, for an index and for its queries. There is one for each language, ready to use with a dictionary:

| Analyzer | Text | Dictionary |
| --- | --- | --- |
| `LinderaJapaneseAnalyzer` | Japanese | IPADIC |
| `LinderaKoreanAnalyzer` | Korean | ko-dic |
| `LinderaChineseAnalyzer` | Chinese | CC-CEDICT, or Jieba |

```java
Analyzer analyzer;
try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic")) {
  analyzer = new LinderaJapaneseAnalyzer(dictionary);
}
```

The other two are made in the same way. An analyzer keeps what it needs of the dictionary, which can be closed as soon as the analyzer is made. Close the analyzer when no index uses it any more: it has a native tokenizer.

[Search](search.md) has a program for each language that makes an index with the analyzer, and searches the index.

## What they do

| Step | Japanese | Korean | Chinese |
| --- | --- | --- | --- |
| Normalize the characters | NFKC | NFKC, but not for [the letters of Hangul](#korean) | NFKC |
| Segment the text | In the mode `decompose`, which splits compound words | In the mode `normal` | In the mode `normal` |
| Change the words | To the base form, and without the prolonged sound mark at the end of a long katakana word | To the parts of a compound or an inflected word, and from Hanja to Hangul | |
| Remove the words of some parts of speech | Those that the `JapaneseAnalyzer` of Lucene removes | Those that the `KoreanAnalyzer` of Lucene removes | |
| Remove the terms that are only punctuation and symbols | Yes | Yes | Yes |
| Make the letters lower case | Yes | Yes | Yes |
| Remove the stop words | If you give any | If you give any | If you give any |

What an analyzer removes leaves a gap in the positions, so that a phrase query does not match across it.

A term that is not analyzed, as that of a prefix query, gets the first step and the lower case.

## Japanese

| Step | Filter | Example |
| --- | --- | --- |
| Make the width of letters and katakana the same | `unicode_normalize` of Lindera, with NFKC | Ｌｕｃｅｎｅ → Lucene, ﾎﾃﾙ → ホテル |
| Segment, and split compound words | | 関西国際空港 → 関西 / 国際 / 空港 |
| Make inflected words their base form | `japanese_base_form` of Lindera | 飲ん → 飲む |
| Remove the prolonged sound mark at the end of a katakana word of 4 characters or more | `japanese_katakana_stem` of Lindera | サーバー → サーバ |
| Remove the words of some parts of speech | One of the analyzer, for `japanese_stop_tags` of Lindera | で, を |
| Remove the terms that are only punctuation and symbols | `LinderaPunctuationFilter` | 。, （ |
| Make the letters lower case | `LowerCaseFilter` of Lucene | Lucene → lucene |

For 関西国際空港でコーヒーを飲んでいる, the terms are 関西, 国際, 空港, コーヒ, 飲む and いる.

These are the steps of the `JapaneseAnalyzer` of Lucene, with three differences:

- It removes no stop words unless you give them.
- Its first step is NFKC, which changes more characters, such as ㍿ into 株式会社.
- A punctuation mark leaves a gap in the positions.

## Korean

| Step | Filter | Example |
| --- | --- | --- |
| Normalize the characters, but for the letters of Hangul | `mapping` and `unicode_normalize` of Lindera, together [`linderaKoreanNormalize`](filters.md#the-names) | Ｌｕｃｅｎｅ → Lucene, ㎞ → km |
| Segment | | 김치를 → 김치 / 를 |
| Split compound and inflected words into their parts | `korean_decompound` of Lindera | 서울특별시 → 서울 / 특별 / 시, 갔 → 가 / 았 |
| Make a word in Hanja its reading in Hangul | `korean_reading_form` of Lindera | 民國 → 민국 |
| Remove the words of some parts of speech | One of the analyzer, for `korean_stop_tags` of Lindera | 를, 에서, 았 |
| Remove the terms that are only punctuation and symbols | `LinderaPunctuationFilter` | ., · |
| Make the letters lower case | `LowerCaseFilter` of Lucene | Lucene → lucene |

For 서울특별시에서 김치를 먹었다, the terms are 서울, 특별, 시, 김치 and 먹.

These are the steps of the `KoreanAnalyzer` of Lucene, with three differences:

- Its first step is one that `KoreanAnalyzer` does not have. It is NFKC, but for the letters of Hangul that stand alone. NFKC makes ㅋ another character, and ㅋㅋㅋ, an interjection that the analyzer removes, an unknown word. Here ㅋ stays, and its half-width form becomes ㅋ. ㆍ, a letter that is written between words as in 서울ㆍ부산, becomes the middle dot `·`, as `KoreanAnalyzer` takes it for punctuation too. The Hangul filler U+3164, which looks like a blank, becomes a space.
- A punctuation mark leaves a gap in the positions.
- Lindera segments the text, and finds other words in some places. In five articles of Wikipedia with 159,278 characters, 46,057 of the 46,109 terms of `KoreanAnalyzer` are the same, with the same offsets.

About 7,900 words in Hanja are in ko-dic only with a compatibility character, such as 樂 as U+F914, which the first step makes the usual U+6A02. The analyzer does not find such a word as a whole: 樂園 with U+F914 becomes 樂 and 원, and not 낙원.

The readings are those of ko-dic, for a word in Hangul too, and a few of them are wrong: 웨이 becomes 웨이 with a space at the end. `KoreanAnalyzer` gives the same terms.

## Chinese

| Step | Filter | Example |
| --- | --- | --- |
| Make the width of letters the same | `unicode_normalize` of Lindera, with NFKC | Ｌｕｃｅｎｅ → Lucene |
| Segment | | 我在图书馆 → 我 / 在 / 图书馆 |
| Remove the terms that are only punctuation and symbols | `LinderaPunctuationFilter` | 。, 《 |
| Make the letters lower case | `LowerCaseFilter` of Lucene | Lucene → lucene |

For 他在北京的图书馆，看Ｌｕｃｅｎｅ。 the terms are 他, 在, 北京, 的, 图书馆, 看 and lucene.

The dictionary decides the words. CC-CEDICT has long ones, such as 图书馆, and Jieba shorter ones, 图书 and 馆.

It is different from the `SmartChineseAnalyzer` of Lucene:

- It does not stem English words: dogs stays dogs, and does not become dog.
- It knows the words in traditional characters, if the dictionary has them. With CC-CEDICT, 計算機 is one term, which `SmartChineseAnalyzer` splits into 3 characters.

Neither makes traditional and simplified characters the same: a search for 計算機 does not find 计算机.

## Change an analyzer

Each analyzer has another constructor, which takes a user dictionary, or `null` for none, and:

| Analyzer | Mode | Parts of speech to remove | Stop words |
| --- | --- | --- | --- |
| `LinderaJapaneseAnalyzer` | Yes | Yes | Yes |
| `LinderaKoreanAnalyzer` | No, as `korean_decompound` splits the compound words | Yes | Yes |
| `LinderaChineseAnalyzer` | Yes | No, as CC-CEDICT has none | Yes |

```java
Analyzer analyzer =
    new LinderaJapaneseAnalyzer(
        dictionary,
        null,
        Mode.DECOMPOSE,
        LinderaJapaneseAnalyzer.getDefaultStopTags(),
        new CharArraySet(List.of("いる"), false));
```

The text above then gives no いる. For Chinese, with words that say little about a text:

```java
Analyzer analyzer =
    new LinderaChineseAnalyzer(
        dictionary, null, Mode.NORMAL, new CharArraySet(List.of("的", "了", "在"), false));
```

The stop words are compared with the terms of the index, which are in lower case. Those of Japanese are in their base form, and with no prolonged sound mark at the end. Those of Korean are the parts of a word, in Hangul.

The parts of speech are those of the dictionary, IPADIC or ko-dic. With another dictionary, give its own.

## Choose the steps

For any other change, make the analyzer of [the filters](filters.md). Each `CustomAnalyzer` here gives the same terms, at the same positions, as the analyzer of the language. Add, remove or replace a line to change a step.

For Japanese:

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

For example, without `linderaJapaneseKatakanaStem`, コーヒー stays as it is.

For Korean:

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .addCharFilter("linderaKoreanNormalize")
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ko-dic")
        .addTokenFilter("linderaKoreanDecompound")
        .addTokenFilter("linderaKoreanReadingForm")
        .addTokenFilter("linderaKoreanStopTags")
        .addTokenFilter("linderaPunctuation")
        .addTokenFilter("lowercase")
        .build();
```

For Chinese:

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .addCharFilter("linderaUnicodeNormalize")
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-cc-cedict")
        .addTokenFilter("linderaPunctuation")
        .addTokenFilter("lowercase")
        .build();
```

Two things differ. The analyzer of the language is faster when there are several filters of Lindera, as it makes [one call](filters.md#many-filters) of the native library for all of them. And the offsets can differ for a character that the first step makes several words of, such as ㍿: see [Limits](filters.md#limits).
