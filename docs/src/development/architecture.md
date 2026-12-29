# Architecture

lindera-lucene is a layer between two libraries, and holds no analysis of its own:

| Layer | What it has |
| --- | --- |
| Lindera, in Rust | The dictionaries, the segmentation, and the filters |
| lindera-java, `dev.lindera:lindera` | The API of Lindera in Java, over JNI, and the native libraries. It does not depend on Lucene |
| lindera-lucene | The types of Lucene over lindera-java |

What Lindera can do for all its bindings belongs in Lindera or in lindera-java. Here is only what needs a type of Lucene: the life cycle of a `TokenStream`, the attributes, and the factories for the SPI.

## Files

| File | Content |
| --- | --- |
| `LinderaTokenizer.java` | The `Tokenizer`. `reset()` reads the input and tokenizes all of it in one call of lindera-java; `incrementToken()` copies one token to the attributes |
| `LinderaTokenizerFactory.java` | The `TokenizerFactory`. It reads the arguments, loads the dictionaries, and keeps one Lindera tokenizer for all that it creates |
| `LinderaCharFilter.java` | The `CharFilter`. The first `read()` reads the input and filters all of it in one call; `correct()` maps an offset back |
| `LinderaTokenFilter.java` | The `TokenFilter`. The first `incrementToken()` reads all the tokens of its input, makes Lindera tokens of the attributes, and filters them in one call |
| `AbstractLinderaCharFilterFactory.java`, `AbstractLinderaTokenFilterFactory.java`, `AbstractLinderaTagsFilterFactory.java` | What the factories of the filters share: each makes its Lindera filter, and keeps it for all that it creates. The last one reads the files of the parts of speech |
| `LinderaCharFilterFactory.java`, `LinderaTokenFilterFactory.java` | The factories for any filter, with the name `lindera` |
| The other `Lindera*FilterFactory.java` | A factory for each filter with a name of its own. It has the name, the arguments, and nothing else |
| `LinderaPunctuationFilter.java` | The only filter that is not of Lindera |
| `KoreanNormalization.java` | The two Lindera filters that normalize Korean text, for the analyzer and for `linderaKoreanNormalize`. It makes the map of the characters from `java.text.Normalizer` |
| `LinderaDefaults.java` | The arguments that the analyzers and the factories share, and the parts of speech that the analyzers of Lucene remove |
| `AbstractLinderaAnalyzer.java` | What the analyzers share. The Lindera filters of a language are in the pipeline of one Lindera tokenizer, for one call of the native library for a text. The rest is in Java: the stop tags, as the pipeline does not tell how many tokens it removed at the end of a text; the punctuation; the lower case; and the stop words |
| `LinderaJapaneseAnalyzer.java`, `LinderaKoreanAnalyzer.java`, `LinderaChineseAnalyzer.java` | The `Analyzer` of each language: its Lindera filters, its defaults, and its constructors |
| `tokenattributes/LinderaTokenAttribute.java`, `LinderaTokenAttributeImpl.java` | The attribute with the token of Lindera, and with the dictionary, which `LinderaTokenFilter` needs |
| `META-INF/services/org.apache.lucene.analysis.*Factory` | The entries of the factories for the SPI |

They are in the package `dev.lindera.lucene.analysis`, under `src/main/`.

## A new filter of Lindera

A new filter works at once, with the name `lindera`. To give it a name of its own:

1. Add a class for it, such as `LinderaJapaneseKanaFilterFactory`. The name is the name of the class without `FilterFactory` or `CharFilterFactory`. The SPI of Lucene finds one name for a class, in its own field `NAME`, so each name needs a class.
2. Give it plain arguments. An argument has a default if the analyzer of the language, the filter of Lucene for the same work, or Lindera has one. `true` and `false` are the only values of a switch, and the parts of speech are files.
3. Add it to `META-INF/services/`, to the tables of `TestLinderaNamedFactories.java`, which fails without it, and to [The names](../guide/filters.md#the-names) in both languages.

A filter that Lucene has too, such as `length`, gets no name.

## Native memory

The dictionaries and the Lindera tokenizer are in native memory. `LinderaTokenizer` never closes the Lindera tokenizer that it was given. It is the same for the two filters. A factory of Lucene has no `close`, so what the factories hold is freed by lindera-java, after the garbage collector finds that nothing refers to it. The analyzers have a `close`, which frees their Lindera tokenizer.

## The lower case

The terms of an index and those of `Analyzer.normalize` must be the same. `normalize` cannot run a token filter of Lindera, which needs a dictionary, so the analyzers use the `LowerCaseFilter` of Lucene for both. The two do not agree on every character: Lindera makes `İ` two characters, and Lucene `i`.
