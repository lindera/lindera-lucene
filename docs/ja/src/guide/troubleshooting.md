# トラブルシューティング

factory は作られるときに、辞書を読み込み、フィルターを作ります。そのため、引数の誤りは、最初の文書を処理するときではなく、`CustomAnalyzer.Builder` の `withTokenizer`、`addCharFilter`、`addTokenFilter` の `IllegalArgumentException` になります。Lindera のエラーは、その原因（cause）に入っています。

## 辞書を読み込めない

```text
java.lang.IllegalArgumentException: Cannot load the dictionary /no/such/lindera-ipadic
dev.lindera.LinderaException: Failed to load dictionary from '/no/such/lindera-ipadic': LinderaError(kind=Io, source=Dictionary path does not exist: /no/such/lindera-ipadic)
```

引数 `dictionary` に渡すのは、配布物の zip ではなく、その中にある `lindera-ipadic` のようなディレクトリです。[辞書](installation.md#辞書)を見てください。

```text
java.lang.IllegalArgumentException: Cannot load the dictionary embedded://ipadic
dev.lindera.LinderaException: Failed to load dictionary from 'embedded://ipadic': LinderaError(kind=Dictionary, source=embedded://ipadic: this build does not embed ipadic, which the feature embed-ipadic embeds, and this build embeds no dictionary; load a built dictionary from its directory instead, such as one of a release)
```

lindera-java の jar のネイティブライブラリは、辞書を組み込んでいません。ディレクトリを渡してください。

## ユーザー辞書を読み込めない

```text
java.lang.IllegalArgumentException: Cannot load the user dictionary /no/such/user.csv
dev.lindera.LinderaException: Failed to load user dictionary from '/no/such/user.csv': LinderaError(kind=Io, source=Failed to open user dictionary CSV file: "/no/such/user.csv")
```

相対パスは、JVM の作業ディレクトリから始まります。

## 知らない引数、知らないモード

```text
java.lang.IllegalArgumentException: Unknown parameters: {discardPunctuation=true}
```

```text
java.lang.IllegalArgumentException: Unknown mode: search
dev.lindera.LinderaException: LinderaError(kind=Mode, source=Invalid mode: search)
```

引数は、Lucene の `JapaneseTokenizerFactory` のものとは違います。[factory で作る](tokenizer.md#factory-で作る)を見てください。

## フィルターを作れない

```text
java.lang.IllegalArgumentException: Cannot make the token filter japanese_stemmer: LinderaError(kind=Deserialize, source=unsupported token filter: japanese_stemmer)
dev.lindera.LinderaException: LinderaError(kind=Deserialize, source=unsupported token filter: japanese_stemmer)
```

`kind` に渡した名前のトークンフィルターが、Lindera にありません。文字フィルターは `addCharFilter` に、トークンフィルターは `addTokenFilter` に渡します。[Lindera のどのフィルターでも使う](filters.md#lindera-のどのフィルターでも使う)を見てください。

```text
java.lang.IllegalArgumentException: Cannot make the token filter japanese_stop_tags: args is not valid JSON: expected value at line 1 column 1
dev.lindera.LinderaException: args is not valid JSON: expected value at line 1 column 1
```

引数 `args` は、`{"tags": ["助詞,格助詞,一般"]}` のような JSON のオブジェクトです。

専用の名前があるフィルターでも、メッセージは同じ形で、Lindera でのフィルターの名前が出ます。

```text
java.lang.IllegalArgumentException: Cannot make the token filter korean_decompound: LinderaError(kind=Deserialize, source=unknown type "compound"; expected one of Compound, Inflect, Preanalysis (case-sensitive))
```

引数に渡せる値は、[名前の一覧](filters.md#名前の一覧)にあります。

## フィルターが何も取り除かない

`linderaJapaneseStopTags` など、品詞のファイルを使うフィルターは、品詞の全体を比べます。どの語の品詞とも違う行があっても、エラーにはなりません。多いのは、ハイフンでつないだ Lucene 用のファイルを渡した場合と、品詞の後の段を省いた場合です。[品詞のファイル](filters.md#品詞のファイル)を見てください。

## フィルターの引数についての警告

```text
Warning: unknown argument `minimum` of the token filter `length`, which takes `min` and `max`; it is ignored, and will be an error in v8.0.0
```

この行は、Lindera が標準エラー出力に、プロセスごとに 1 回だけ出します。例外にもなるのは、フィルターに必須の引数のときだけです。`args` に、フィルターが知らないキーか、型の違う値があり、フィルターはそれを無視して動きます。行に書かれたものを直すか、消してください。詳しくは、Lindera の[設定の書き間違い](https://lindera.github.io/lindera/ja/lindera-analysis/configuration.html#設定の書き間違い)を見てください。

## トークンに Lindera の辞書がない

```text
java.lang.IllegalStateException: The tokens have no Lindera dictionary: LinderaTokenFilter comes after a LinderaTokenizer that was made with its dictionary
```

このエラーは、analyzer を作るときではなく、最初のテキストを処理するときに出ます。フィルターの前にあるのが `LinderaTokenizer` ではないトークナイザーか、辞書を渡さずに作った `LinderaTokenizer` です。[lindera-java のフィルターから作る](filters.md#lindera-java-のフィルターから作る)のように、辞書を渡してください。

## A restricted method in java.lang.System has been called

```text
WARNING: A restricted method in java.lang.System has been called
WARNING: java.lang.System::load has been called by dev.lindera.NativeLibrary in an unnamed module (file:/home/me/.m2/repository/dev/lindera/lindera/7.5.0/lindera-7.5.0.jar)
WARNING: Use --enable-native-access=ALL-UNNAMED to avoid a warning for callers in this module
WARNING: Restricted methods will be blocked in a future release unless native access is enabled
```

Java 24 以降は、lindera-java がネイティブライブラリを読み込むときに、この警告を出します。JVM を `--enable-native-access=ALL-UNNAMED` を付けて起動してください。
