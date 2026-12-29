# Troubleshooting

The factories load the dictionaries and make the filters when they are made, so a wrong argument is an `IllegalArgumentException` from `withTokenizer`, `addCharFilter` or `addTokenFilter` of `CustomAnalyzer.Builder`, and not an error of the first document. Its cause is the error of Lindera, if it is from there.

## Cannot load the dictionary

```text
java.lang.IllegalArgumentException: Cannot load the dictionary /no/such/lindera-ipadic
dev.lindera.LinderaException: Failed to load dictionary from '/no/such/lindera-ipadic': LinderaError(kind=Io, source=Dictionary path does not exist: /no/such/lindera-ipadic)
```

The argument `dictionary` is the directory that the archive of a dictionary has, such as `lindera-ipadic`, and not the archive. See [A dictionary](installation.md#a-dictionary).

```text
java.lang.IllegalArgumentException: Cannot load the dictionary embedded://ipadic
dev.lindera.LinderaException: Failed to load dictionary from 'embedded://ipadic': LinderaError(kind=Dictionary, source=embedded://ipadic: this build does not embed ipadic, which the feature embed-ipadic embeds, and this build embeds no dictionary; load a built dictionary from its directory instead, such as one of a release)
```

The native libraries of the jar of lindera-java embed no dictionary. Give a directory.

## Cannot load the user dictionary

```text
java.lang.IllegalArgumentException: Cannot load the user dictionary /no/such/user.csv
dev.lindera.LinderaException: Failed to load user dictionary from '/no/such/user.csv': LinderaError(kind=Io, source=Failed to open user dictionary CSV file: "/no/such/user.csv")
```

A relative path starts at the working directory of the JVM.

## Unknown parameters, or an unknown mode

```text
java.lang.IllegalArgumentException: Unknown parameters: {discardPunctuation=true}
```

```text
java.lang.IllegalArgumentException: Unknown mode: search
dev.lindera.LinderaException: LinderaError(kind=Mode, source=Invalid mode: search)
```

The arguments are not those of the `JapaneseTokenizerFactory` of Lucene. See [With a factory](tokenizer.md#with-a-factory).

## Cannot make the filter

```text
java.lang.IllegalArgumentException: Cannot make the token filter japanese_stemmer: LinderaError(kind=Deserialize, source=unsupported token filter: japanese_stemmer)
dev.lindera.LinderaException: LinderaError(kind=Deserialize, source=unsupported token filter: japanese_stemmer)
```

Lindera has no token filter of the name `kind`. A character filter goes into `addCharFilter`, and a token filter into `addTokenFilter`. See [Any filter of Lindera](filters.md#any-filter-of-lindera).

```text
java.lang.IllegalArgumentException: Cannot make the token filter japanese_stop_tags: args is not valid JSON: expected value at line 1 column 1
dev.lindera.LinderaException: args is not valid JSON: expected value at line 1 column 1
```

The argument `args` is a JSON object, such as `{"tags": ["助詞,格助詞,一般"]}`.

A filter with a name of its own has the same message, with the name of the filter in Lindera:

```text
java.lang.IllegalArgumentException: Cannot make the token filter korean_decompound: LinderaError(kind=Deserialize, source=unknown type "compound"; expected one of Compound, Inflect, Preanalysis (case-sensitive))
```

[The names](filters.md#the-names) has the values of each argument.

## A filter removes nothing

`linderaJapaneseStopTags` and the other filters with a file of parts of speech compare the whole part of speech, and a line that is that of no word is no error. The most common cause is a file for Lucene, with hyphens, or a part of speech without its last levels. See [Files of parts of speech](filters.md#files-of-parts-of-speech).

## A warning about an argument of a filter

```text
Warning: unknown argument `minimum` of the token filter `length`, which takes `min` and `max`; it is ignored, and will be an error in v8.0.0
```

Lindera prints this on standard error, once in a process. There is an exception too only if the filter needs the argument. `args` has a key that the filter does not know, or a value of the wrong type, and the filter works without it. Correct or remove what the line names. See [Mistakes in a Configuration](https://lindera.github.io/lindera/lindera-analysis/configuration.html#mistakes-in-a-configuration) of Lindera.

## The tokens have no Lindera dictionary

```text
java.lang.IllegalStateException: The tokens have no Lindera dictionary: LinderaTokenFilter comes after a LinderaTokenizer that was made with its dictionary
```

This comes with the first text, and not when the analyzer is made. Before the filter there is another tokenizer than `LinderaTokenizer`, or a `LinderaTokenizer` made without its dictionary: give it as in [With a filter of lindera-java](filters.md#with-a-filter-of-lindera-java).

## A restricted method in java.lang.System has been called

```text
WARNING: A restricted method in java.lang.System has been called
WARNING: java.lang.System::load has been called by dev.lindera.NativeLibrary in an unnamed module (file:/home/me/.m2/repository/dev/lindera/lindera/7.5.0/lindera-7.5.0.jar)
WARNING: Use --enable-native-access=ALL-UNNAMED to avoid a warning for callers in this module
WARNING: Restricted methods will be blocked in a future release unless native access is enabled
```

Java 24 and later print this when lindera-java loads its native library. Start the JVM with `--enable-native-access=ALL-UNNAMED`.
