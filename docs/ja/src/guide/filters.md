# フィルター

Lindera には独自のフィルターがあります。文字フィルターは、分かち書きの前にテキストを変えます。トークンフィルターは、トークンを変え、つなぎ、分け、取り除きます。`LinderaCharFilter` と `LinderaTokenFilter` は、そのどれでも Lucene のコンポーネントとして動かします。

## factory で作る

`LinderaCharFilterFactory` と `LinderaTokenFilterFactory` の SPI の名前は `lindera` で、引数は同じです。

| 引数 | 必須 | 値 |
| --- | --- | --- |
| `kind` | はい | `unicode_normalize` や `japanese_base_form` などの、Lindera でのフィルターの名前 |
| `args` | いいえ | フィルターの引数の JSON のオブジェクト。引数が必要なフィルターもあります |

Lucene の factory は文字列しか受け取らないので、引数は JSON で書きます。Java の text block なら、エスケープは要りません。

```java
String nfkc =
    """
    {"kind": "nfkc"}
    """;
String particles =
    """
    {"tags": ["助詞,格助詞,一般"]}
    """;
Analyzer analyzer =
    CustomAnalyzer.builder()
        .addCharFilter("lindera", "kind", "unicode_normalize", "args", nfkc)
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .addTokenFilter("lindera", "kind", "japanese_base_form")
        .addTokenFilter("lindera", "kind", "japanese_stop_tags", "args", particles)
        .build();
```

「ﾎﾃﾙに泊まった」の結果は次のとおりです。

| 語 | offset | position increment | フィルターがしたこと |
| --- | --- | --- | --- |
| ホテル | 0-3 | 1 | `unicode_normalize` が半角カタカナを全角にしました |
| 泊まる | 4-7 | 2 | `japanese_base_form` が「泊まっ」を原形にしました。`japanese_stop_tags` が前の助詞「に」を取り除いたので、その所が空きます |
| た | 7-8 | 1 | |

フィルターの名前と引数は、[Lindera のフィルターのリファレンス](https://lindera.github.io/lindera/lindera-analysis/filters.html)にあります。

## lindera-java のフィルターから作る

コンストラクターは、lindera-java のフィルターを受け取ります。その引数は、JSON の代わりに `Map` でも渡せます。フィルターは渡した側が持ち続け、使う analyzer がなくなったら閉じます。1 つの Lindera のフィルターを、いくつの Lucene のフィルターからでも、どのスレッドからでも使えます。

`LinderaTokenFilter` はトークンの辞書を必要とし、それをトークナイザーから受け取ります。`LinderaTokenizer` は、辞書も渡して作ってください。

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

## Lucene のフィルターと組み合わせる

Lucene のフィルターは、Lindera のフィルターの前にも、間にも、後にも置けます。Lindera のトークンフィルターは、前のフィルターが変えた後の語、offset、position を受け取ります。類義語のように Lucene のフィルターが加えたトークンは、Lindera では、詳細のない未知語として扱います。

Lindera のトークンフィルターはトークンをつないだり分けたりするので、`KeywordAttribute` や `PayloadAttribute` のような、自分が知らない属性を引き継ぎません。それらを付けるフィルターは、後に置いてください。

小文字にするには、Lindera の `lowercase` ではなく、Lucene の `lowercase` を使ってください。前方一致やワイルドカードのクエリの語を整える `Analyzer.normalize` は、Lindera の文字フィルターは動かしますが、辞書を必要とするトークンフィルターは動かしません。

## 重なるトークン

`korean_decompound` のモード `mixed` は、複合語を残し、同じ場所にその部分を並べます。ko-dic の辞書で「서울특별시에서」を解析した結果は次のとおりです。

| 語 | offset | position increment | position length |
| --- | --- | --- | --- |
| 서울특별시 | 0-5 | 1 | 3 |
| 서울 | 0-2 | 0 | 1 |
| 특별 | 2-4 | 1 | 1 |
| 시 | 4-5 | 1 | 1 |
| 에서 | 5-7 | 1 | 1 |

インデックスは position length を残しません。インデックスを作る analyzer では、部分だけを残すモード `discard` なら、フレーズクエリが正確になります。

## 多くのフィルターを使う

`LinderaTokenFilter` は、1 つごとに、テキストのすべてのトークンをネイティブライブラリとやり取りします。間に Lucene のフィルターを挟まずに続けるなら、[トークナイザーの中で動かす](tokenizer.md#lindera-のフィルター)と、呼び出しが 1 回で済みます。あるマシンで、10 万字の小説に 4 つのフィルターをかけると、トークナイザーの中では 50 ms、1 つずつでは 222 ms でした。

## 制限

- どちらのフィルターも、最初の文字や最初の語を出す前に、入力をすべてメモリに読み込みます。
- 文字フィルターが 1 文字を複数の文字に置き換え、トークナイザーがそれを分けると、前の方の語の範囲は、元の文字の先頭の空の範囲になります。NFKC とモード `decompose` では、「㍿」は「株式」（0-0）と「会社」（0-1）になります。Lucene は、offset が語の開始か終了かを文字フィルターに伝えないためです。トークナイザーの中で動かすと、どちらの語の範囲も 0-1 になります。
- 同じ理由で、文字フィルターが削除したテキストは、その前の語の範囲に入ります。`<b>東京</b>都` のタグを `regex` で削除すると、「東京」の範囲は `</b>` を含む 3-9、「都」の範囲は 9-10 になります。タグのために作られた Lucene の `HTMLStripCharFilter` でも、範囲は同じです。トークナイザーの中で動かすと、「東京」の範囲は 3-5 になります。
- `japanese_dependency` にはモデルのファイルが、`japanese_dependency_pair` にはその前に `japanese_dependency` が必要です。lindera-lucene のテストは、この 2 つを確かめていません。
