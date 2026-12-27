# Analyzer

`LinderaAnalyzer` は、日本語のテキストを検索するための analyzer で、IPADIC の辞書があればそのまま使えます。処理は Lucene の `JapaneseAnalyzer` と同じ並びで、違いは 3 つあります。停止語は、渡さないかぎり取り除きません。最初の処理が NFKC なので、「㍿」を「株式会社」にするなど、より多くの文字を変えます。句読点や括弧の所は position が空くので、フレーズクエリはそこをまたいで一致しません。

```java
Analyzer analyzer;
try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic")) {
  analyzer = new LinderaAnalyzer(dictionary);
}
```

analyzer は辞書のうち必要なものを持ち続けるので、辞書は analyzer を作ったらすぐに閉じられます。analyzer はネイティブのトークナイザーを持つので、使うインデックスがなくなったら閉じてください。

## 処理の内容

| 処理 | フィルター | 例 |
| --- | --- | --- |
| 英字とカタカナの幅を揃える | Lindera の `unicode_normalize`（NFKC） | Ｌｕｃｅｎｅ → Lucene、ﾎﾃﾙ → ホテル |
| 分かち書きし、複合語を分割する | | 関西国際空港 → 関西 / 国際 / 空港 |
| 活用した語を原形にする | Lindera の `japanese_base_form` | 飲ん → 飲む |
| 4 文字以上のカタカナ語の末尾の長音記号を取り除く | Lindera の `japanese_katakana_stem` | サーバー → サーバ |
| 決まった品詞の語と、句読点や記号だけの語を取り除く | `LinderaAnalyzer` が持つフィルター | で、を、。、（ |
| 英字を小文字にする | Lucene の `LowerCaseFilter` | Lucene → lucene |
| 停止語があれば取り除く | Lucene の `StopFilter` | |

「関西国際空港でコーヒーを飲んでいる」の語は、「関西」「国際」「空港」「コーヒ」「飲む」「いる」です。

前方一致のクエリの語のように解析しない語には、最初の処理と小文字化だけをかけます。

## 設定を変える

もう 1 つのコンストラクターは、ユーザー辞書（なければ `null`）、モード、取り除く品詞、停止語を受け取ります。

```java
Analyzer analyzer =
    new LinderaAnalyzer(
        dictionary,
        null,
        Mode.DECOMPOSE,
        LinderaAnalyzer.getDefaultStopTags(),
        new CharArraySet(List.of("いる"), false));
```

これで、同じテキストから「いる」が出なくなります。停止語は、インデックスに入る語と比べます。つまり、原形で、小文字で、末尾の長音記号のない形で書きます。

品詞のタグは IPADIC のものです。ほかの辞書では、その辞書のタグを渡してください。

別のフィルターを使うなど、それ以外の変更をするときは、[フィルター](filters.md)を並べた `CustomAnalyzer` を作ります。

## 制限

analyzer は lindera-java の `TokenizerBuilder` で作ります。`TokenizerBuilder` は、環境変数 `LINDERA_CONFIG_FILE` が指す設定ファイルを読み、そのフィルターも加えます。`LinderaAnalyzer` を作る環境では、この変数を設定しないでください。設定せずに作ったインデックスと、語が一致しなくなります。

## プログラムの例

リポジトリの `examples/Analyze.java` は、`LinderaAnalyzer` と、単語の読みを語にする `CustomAnalyzer` でテキストを解析します。

```java
{{#include ../../../../examples/Analyze.java:example}}
```

ライブラリをビルドし、クラスパスを書き出すコマンドは、[クイックスタート](quickstart.md)にあります。その後、次のように動かします。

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
