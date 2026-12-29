# Filters

Lindera has filters of its own: character filters, which change a text before the segmentation, and token filters, which change, join, split or remove the tokens. Each is a component of Lucene here, which a `CustomAnalyzer` takes by its name:

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .addCharFilter("linderaUnicodeNormalize")
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .addTokenFilter("linderaJapaneseBaseForm")
        .addTokenFilter("linderaJapaneseStopTags")
        .build();
```

For ﾎﾃﾙに泊まった, it gives:

| Term | Offsets | Position increment | What the filters did |
| --- | --- | --- | --- |
| ホテル | 0-3 | 1 | `linderaUnicodeNormalize` made the half-width katakana full-width |
| 泊まる | 4-7 | 2 | `linderaJapaneseBaseForm` made 泊まっ its base form. `linderaJapaneseStopTags` removed the particle に before it, which leaves a gap, and た after it |

## The names

A name has the language, when the filter is for one, and what the filter does. An argument that is not required has the value that [the analyzer of the language](analyzer.md) uses, or that the filter of Lucene for the same work has, or else the default of Lindera.

For any language:

| Name | What it does | Arguments |
| --- | --- | --- |
| `linderaUnicodeNormalize`, a character filter | Makes the text one of the normalization forms of Unicode | `kind`: `nfc`, `nfd`, `nfkc` (the default) or `nfkd` |
| `linderaPunctuation` | Removes the terms that have only punctuation, symbols and spaces. It keeps the symbols above U+FFFF, such as most emoji | None |

For Japanese, with a dictionary such as IPADIC:

| Name | What it does | Arguments |
| --- | --- | --- |
| `linderaJapaneseIterationMark`, a character filter | Replaces the iteration marks with what they repeat: 時々 → 時時 | `normalizeKanji`, `normalizeKana`: `true` (the default) or `false` |
| `linderaJapaneseBaseForm` | Makes an inflected word its base form: 飲ん → 飲む | None |
| `linderaJapaneseReadingForm` | Makes a word its reading: 東京 → トウキョウ | None |
| `linderaJapaneseStopTags` | Removes the words of some parts of speech | `tags`: [files](#files-of-parts-of-speech). By default, those that `LinderaJapaneseAnalyzer` removes, which are for IPADIC |
| `linderaJapaneseKeepTags` | Keeps only the words of some parts of speech | `tags`, required |
| `linderaJapaneseCompoundWord` | Joins the words of some parts of speech that follow each other | `tags`, required. `newTag`: the part of speech of the joined word, by default `複合語` |
| `linderaJapaneseNumber` | Writes the words for numbers in Arabic numerals: 十 → 10 | `tags`: the parts of speech of the words to change, by default any |
| `linderaJapaneseKatakanaStem` | Removes the prolonged sound mark at the end of a katakana word: サーバー → サーバ | `min`: only words with more characters than this, by default `3` |
| `linderaJapaneseKana` | Writes the kana in one script: コーヒー → こーひー | `kind`, required: `hiragana` or `katakana` |
| `linderaJapaneseDependency`, `linderaJapaneseDependencyPair` | Make terms of a word and the word that it depends on: 頭痛>治す | See [Pairs of words](#pairs-of-words) |

For Korean, with ko-dic:

| Name | What it does | Arguments |
| --- | --- | --- |
| `linderaKoreanNormalize`, a character filter | Makes the text NFKC, but keeps the letters of Hangul that stand alone, such as ㅋ, for which ko-dic has words. Makes ㆍ between words the middle dot, and the Hangul filler U+3164 a space. Use it for Korean, and not `linderaUnicodeNormalize` | None |
| `linderaKoreanDecompound` | Splits the compound and the inflected words into their parts: 서울특별시 → 서울 / 특별 / 시 | `mode`: `discard` (the default), or `mixed`, which [keeps the word too](#tokens-over-other-tokens). `types`: some of `Compound`, `Inflect` and `Preanalysis`, separated by commas, by default all |
| `linderaKoreanReadingForm` | Makes a word in Hanja its reading in Hangul: 民國 → 민국 | None |
| `linderaKoreanStopTags` | Removes the words of some parts of speech | `tags`: [files](#files-of-parts-of-speech). By default, those that the `KoreanAnalyzer` of Lucene removes |
| `linderaKoreanKeepTags` | Keeps only the words of some parts of speech | `tags`, required |
| `linderaKoreanCompoundWord` | Joins the words of some parts of speech that follow each other | `tags`, required. `newTag`: the part of speech of the joined word, by default `복합어` |
| `linderaKoreanNumber` | Writes the words for numbers in Arabic numerals: 만 → 10000 | `tags`: the parts of speech of the words to change, by default `SN` and `NR` |

An inflected word of Korean has the tags of its parts, such as `VV+EP`, and no filter takes that for `VV`. Put `linderaKoreanDecompound` first.

For Chinese, there are the two of any language, and those of Lucene: `linderaPunctuation` for the punctuation, and `stop` for the words to remove. [Analyzer](analyzer.md#choose-the-steps) has the filters of each language in their order.

## Files of parts of speech

`tags` takes the names of files in UTF-8, separated by commas. A file has one part of speech on each line, and a line that starts with `#` is a comment. `CustomAnalyzer.builder(Path)` takes the directory of the files; with `builder()`, they are resources of the class path.

With the file `numbers.txt`:

```text
# The numbers of IPADIC
名詞,数
```

this analyzer joins the digits of a number, and gives 123 and 円 for 一二三円:

```java
Analyzer analyzer =
    CustomAnalyzer.builder(Path.of("/path/to/conf"))
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .addTokenFilter("linderaJapaneseCompoundWord", "tags", "numbers.txt")
        .addTokenFilter("linderaJapaneseNumber")
        .build();
```

A joined word has the part of speech `newTag`, and not that of its parts. `linderaKoreanNumber` changes only the words of `SN` and `NR` by default, so give `linderaKoreanCompoundWord` the `newTag` `NR` before it: 10만 then becomes 100000, and stays 10만 without it.

A part of speech is written as the dictionary has it, in full. For IPADIC, that is up to 4 levels with commas between them, without the `*` of an empty level: `助詞,格助詞,一般` is the particle に, and `助詞` alone is not. The filters for Korean compare the first detail of a word, such as `JKS`.

A file for the `japanesePartOfSpeechStop` filter of Lucene has hyphens in place of the commas. A line such as `助詞-格助詞-一般` then removes nothing, with no error.

## Pairs of words

`linderaJapaneseDependency` finds which phrase of a text depends on which, and `linderaJapaneseDependencyPair` makes the terms of it. The first needs a model for the dictionary, which the [releases of Lindera](https://github.com/lindera/lindera/releases) have for IPADIC: `lindera-dependency-ipadic-<version>.zip`.

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .addTokenFilter(
            "linderaJapaneseDependency",
            "model",
            "/path/to/lindera-dependency-ipadic/dependency.model")
        .addTokenFilter("linderaJapaneseDependencyPair")
        .build();
```

For 頭痛を治す薬を飲んだ。, the terms are 頭痛>治す, 治す>薬 and 薬>飲む. No word is left, so they are for a field of their own. Put no filter that changes the tokens before `linderaJapaneseDependency`.

`linderaJapaneseDependencyPair` has three arguments:

| Argument | Values, the default first |
| --- | --- |
| `form` | `word`; or `word_particle`, for pairs such as 頭痛/を>治す, and none for a phrase without a particle |
| `compound` | `none`; `dependent`, for the whole of a compound noun, and not its last word only, as the first of a pair; or `both`, for the second too |
| `compoundNumber` | `keep`; or `drop_leading`, for a compound noun without the numbers, and their counter, that it begins with |

## Filters that Lucene has too

Lindera also has filters that are for no language. Most have one in Lucene for the same work, which has no need to hand the tokens to the native library:

| Filter of Lindera | Name in Lucene |
| --- | --- |
| `mapping`, the character filter | `mapping` |
| `regex` | `patternReplace` |
| `length` | `length` |
| `stop_words` | `stop` |
| `keep_words` | `keepWord` |
| `lowercase`, `uppercase` | `lowercase`, `uppercase` |

## Any filter of Lindera

The name `lindera` runs any character filter or token filter of Lindera, also one that has no name here, such as the token filter `mapping`. `LinderaCharFilterFactory` and `LinderaTokenFilterFactory` have the same arguments:

| Argument | Required | Value |
| --- | --- | --- |
| `kind` | Yes | The name of the filter in Lindera, such as `unicode_normalize` or `japanese_base_form` |
| `args` | No | The arguments of the filter, a JSON object. Some filters need them |

A factory of Lucene takes only strings, so the arguments are JSON. A text block of Java needs no escapes in it:

```java
String particles =
    """
    {"tags": ["助詞,格助詞,一般"]}
    """;
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .addTokenFilter("lindera", "kind", "japanese_stop_tags", "args", particles)
        .build();
```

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

`linderaKoreanDecompound` with the mode `mixed` keeps a compound word, and puts its parts at the same place. For 서울특별시에서, with the ko-dic dictionary:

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
