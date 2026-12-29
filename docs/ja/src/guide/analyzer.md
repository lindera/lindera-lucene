# Analyzer

`LinderaJapaneseAnalyzer` は、日本語のテキストを検索するための analyzer で、IPADIC の辞書があればそのまま使えます。処理は Lucene の `JapaneseAnalyzer` と同じ並びで、違いは 3 つあります。停止語は、渡さないかぎり取り除きません。最初の処理が NFKC なので、「㍿」を「株式会社」にするなど、より多くの文字を変えます。句読点や括弧の所は position が空くので、フレーズクエリはそこをまたいで一致しません。

```java
Analyzer analyzer;
try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic")) {
  analyzer = new LinderaJapaneseAnalyzer(dictionary);
}
```

analyzer は辞書のうち必要なものを持ち続けるので、辞書は analyzer を作ったらすぐに閉じられます。analyzer はネイティブのトークナイザーを持つので、使うインデックスがなくなったら閉じてください。

[検索](search.md)に、この analyzer でインデックスを作って検索するプログラムがあります。韓国語と中国語には、フィルターを並べた analyzer の例があります。

## 処理の内容

| 処理 | フィルター | 例 |
| --- | --- | --- |
| 英字とカタカナの幅を揃える | Lindera の `unicode_normalize`（NFKC） | Ｌｕｃｅｎｅ → Lucene、ﾎﾃﾙ → ホテル |
| 分かち書きし、複合語を分割する | | 関西国際空港 → 関西 / 国際 / 空港 |
| 活用した語を原形にする | Lindera の `japanese_base_form` | 飲ん → 飲む |
| 4 文字以上のカタカナ語の末尾の長音記号を取り除く | Lindera の `japanese_katakana_stem` | サーバー → サーバ |
| 決まった品詞の語を取り除く | `LinderaJapaneseAnalyzer` が持つ、Lindera の `japanese_stop_tags` と同じ働きのフィルター | で、を |
| 句読点や記号だけの語を取り除く | `LinderaPunctuationFilter` | 。、（ |
| 英字を小文字にする | Lucene の `LowerCaseFilter` | Lucene → lucene |
| 停止語があれば取り除く | Lucene の `StopFilter` | |

「関西国際空港でコーヒーを飲んでいる」の語は、「関西」「国際」「空港」「コーヒ」「飲む」「いる」です。

前方一致のクエリの語のように解析しない語には、最初の処理と小文字化だけをかけます。

## 設定を変える

もう 1 つのコンストラクターは、ユーザー辞書（なければ `null`）、モード、取り除く品詞、停止語を受け取ります。

```java
Analyzer analyzer =
    new LinderaJapaneseAnalyzer(
        dictionary,
        null,
        Mode.DECOMPOSE,
        LinderaJapaneseAnalyzer.getDefaultStopTags(),
        new CharArraySet(List.of("いる"), false));
```

これで、同じテキストから「いる」が出なくなります。停止語は、インデックスに入る語と比べます。つまり、原形で、小文字で、末尾の長音記号のない形で書きます。

品詞のタグは IPADIC のものです。ほかの辞書では、その辞書のタグを渡してください。

それ以外の変更をするときは、[フィルター](filters.md)を並べて analyzer を作ります。次の `CustomAnalyzer` の語と position は、`new LinderaJapaneseAnalyzer(dictionary)` と同じです。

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

行を足す、消す、置き換えると、その処理が変わります。たとえば `linderaJapaneseKatakanaStem` の行を消すと、「コーヒー」はそのまま残ります。

違いは 2 つあります。`LinderaJapaneseAnalyzer` は、Lindera の処理をまとめて[ネイティブライブラリの 1 回の呼び出し](filters.md#多くのフィルターを使う)で済ませるので、速くなります。また、「㍿」のように NFKC が複数の語にする文字では、offset が違うことがあります（[制限](filters.md#制限)を参照）。
