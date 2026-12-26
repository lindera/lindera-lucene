# Troubleshooting

The factory loads the dictionaries when it is made, so a wrong argument is an `IllegalArgumentException` from `CustomAnalyzer.Builder.withTokenizer`, and not an error of the first document. Its cause has the message of Lindera.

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

## A restricted method in java.lang.System has been called

```text
WARNING: A restricted method in java.lang.System has been called
WARNING: java.lang.System::load has been called by dev.lindera.NativeLibrary in an unnamed module (file:/home/me/.m2/repository/dev/lindera/lindera/7.4.3/lindera-7.4.3.jar)
WARNING: Use --enable-native-access=ALL-UNNAMED to avoid a warning for callers in this module
WARNING: Restricted methods will be blocked in a future release unless native access is enabled
```

Java 24 and later print this when lindera-java loads its native library. Start the JVM with `--enable-native-access=ALL-UNNAMED`.
