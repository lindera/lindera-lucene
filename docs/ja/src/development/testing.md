# テスト

## テストの流し方

```shell
./mvnw verify
```

最初の実行では、Lindera のリリースから IPADIC（`lindera-ipadic-7.5.0.zip`）、ko-dic（`lindera-ko-dic-7.5.0.zip`）、CC-CEDICT（`lindera-cc-cedict-7.5.0.zip`）の 3 つの辞書と、IPADIC 用の係り受けのモデル（`lindera-dependency-ipadic-7.5.0.zip`）をダウンロードし、SHA-256 を `pom.xml` の値と照らして、ローカルの Maven リポジトリに残します。ビルドのたびに、それらを `target/dictionaries/` に展開します。

テストを 1 つだけ流すには、次のようにします。

```shell
./mvnw verify -Dtest=TestLinderaTokenizer#testSegments
```

## テストが確かめること

| ファイル | 確かめること |
| --- | --- |
| `TestLinderaTokenizer.java` | モードごと、Lucene の文字フィルターの後、Lindera のトークンフィルターの後の、語とその offset・position。属性。サロゲート。`BaseTokenStreamTestCase` の検査を使った、ランダムなテキスト |
| `TestLinderaTokenizerFactory.java` | factory の引数とそのエラー、ユーザー辞書、SPI の名前と `CustomAnalyzer` からの利用 |
| `TestLinderaCharFilter.java` | Lindera の文字フィルターごとの、テキストと offset。前や後に Lucene の文字フィルターがあるときも確かめます |
| `TestLinderaTokenFilter.java` | トークナイザーの後に置いた各トークンフィルターの結果が、トークナイザーの中で動かした結果と同じこと。取り除いた、つないだ、分けた、重ねたトークンの position。前に Lucene のフィルターがあるとき。係り受けの 2 つのフィルター。辞書がないときのエラー |
| `TestLinderaCharFilterFactory.java`、`TestLinderaTokenFilterFactory.java` | factory の引数とそのエラー、SPI の名前と、日本語・韓国語・中国語の `CustomAnalyzer` からの利用 |
| `TestLinderaNamedFactories.java` | 名前ごとの結果が、同じ引数を渡した `lindera` と同じこと。テストのない名前がないこと。品詞のファイル。`linderaKoreanNormalize` が各文字を何に変えるか。エラー |
| `TestLinderaPunctuationFilter.java` | 取り除く文字と、末尾も含めた position |
| `LinderaAnalyzerTestCase.java` | どの言語の analyzer にも共通のテストです。語が、同じ処理を並べた `CustomAnalyzer` と同じこと。取り除いた語をまたぐフレーズ。`close`。ランダムなテキスト |
| `TestLinderaJapaneseAnalyzer.java`、`TestLinderaKoreanAnalyzer.java`、`TestLinderaChineseAnalyzer.java` | 既定の設定と、設定ごとの語。`normalize` の語。日本語では、環境変数が設定ファイルを指すときも確かめます |

Lucene のテストフレームワークを使います。実行のたびに、シード、ロケール、タイムゾーンがランダムに選ばれます。テストが失敗すると、`-Dtests.seed=<シード>` を含む Gradle のコマンドが出力されます。このオプションを `./mvnw verify` に付けると、同じシードで流し直せます。

## CI

| ワークフロー | 起動するとき | 流すもの |
| --- | --- | --- |
| `regression.yml` | pull request と、`main` への push のたび | Format は、整形と Javadoc の検査です。Test は、Linux・macOS・Windows の x86_64 と ARM64 で、Java 21 と 25 を使って `./mvnw verify` を流します。Windows の ARM64 には Temurin の Java 25 がないので、Java 21 だけです。Linux の x86_64 と Java 25 のジョブは、[クイックスタート](../guide/quickstart.md)と[検索](../guide/search.md)の例も動かします |
| `periodic.yml` | 毎週日曜 | 同じものと、Linux の x86_64 で最新の JDK を使ったテスト |
| `release.yml` | タグ | 公開の前に、`regression.yml` と同じもの（[リリース](release.md)を参照） |
| `deploy-docs.yml` | ドキュメントの変更 | 本のビルド（[ドキュメント](documentation.md)を参照） |

どれも手動で起動できます。
