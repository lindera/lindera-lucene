# トークナイザー

## factory で作る

`LinderaTokenizerFactory` の SPI の名前は `lindera` で、`CustomAnalyzer` はこの名前で factory を見つけます。引数は次のとおりです。

| 引数 | 必須 | 値 |
| --- | --- | --- |
| `dictionary` | はい | Lindera のビルド済みの辞書のディレクトリ。ソースからビルドしたネイティブライブラリに組み込んだ辞書なら `embedded://<名前>` |
| `userDictionary` | いいえ | 辞書に単語を加える CSV ファイルか、ビルド済みのユーザー辞書 |
| `mode` | いいえ | 既定の `normal` か、複合語を分割する `decompose` |

factory は作られるときに辞書を読み込み、factory が作るすべてのトークナイザーがその辞書を共有します。パスはファイルのパスです。Lucene の `ResourceLoader` では探しません。

### 複合語を分割する

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic", "mode", "decompose")
        .build();
```

| モード | 関西国際空港限定トートバッグ |
| --- | --- |
| `normal` | 関西国際空港 / 限定 / トートバッグ |
| `decompose` | 関西 / 国際 / 空港 / 限定 / トートバッグ |

### 単語を加える

CSV ファイルの 1 行に、単語、品詞、読みを書きます。次は 1 語だけの `user.csv` です。

```text
トートバッグ限定,カスタム名詞,トートバッグゲンテイ
```

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer(
            "lindera",
            "dictionary", "/path/to/lindera-ipadic",
            "userDictionary", "/path/to/user.csv")
        .build();
```

| ユーザー辞書 | トートバッグ限定販売 |
| --- | --- |
| なし | トートバッグ / 限定 / 販売 |
| `user.csv` | トートバッグ限定 / 販売 |

## Lindera のトークナイザーから作る

`LinderaTokenizer` は lindera-java のトークナイザーを受け取ります。渡した側がそれを持ち続け、使う analyzer がなくなったら閉じます。1 つの Lindera のトークナイザーを、いくつの Lucene のトークナイザーからでも、どのスレッドからでも使えます。

```java
dev.lindera.Tokenizer lindera =
    new TokenizerBuilder().setDictionary("/path/to/lindera-ipadic").build();
Analyzer analyzer =
    new Analyzer() {
      @Override
      protected TokenStreamComponents createComponents(String fieldName) {
        return new TokenStreamComponents(new LinderaTokenizer(lindera));
      }
    };
```

トークナイザーの後に [`LinderaTokenFilter`](filters.md) を置くときは、辞書も必要です。Lindera のトークナイザーを作った `Dictionary` を、`new LinderaTokenizer(lindera, dictionary)` のように渡してください。

### Lindera のフィルター

`TokenizerBuilder` には、Lindera の文字フィルターとトークンフィルターを加えられます。フィルターはトークナイザーの中で動きます。多くのフィルターを使うときは、[フィルターごとに Lucene のコンポーネントにする](filters.md#多くのフィルターを使う)より速くなります。次の例は格助詞を取り除きます。

```java
dev.lindera.Tokenizer lindera =
    new TokenizerBuilder()
        .setDictionary("/path/to/lindera-ipadic")
        .appendTokenFilter("japanese_stop_tags", Map.of("tags", List.of("助詞,格助詞,一般")))
        .build();
```

トークンフィルターが付けた position は、語の position increment と position length になります。「東京都に住む」では、取り除いた助詞「に」の所が空くので、フレーズクエリはそこをまたいで一致しません。

| 語 | offset | position increment |
| --- | --- | --- |
| 東京 | 0-2 | 1 |
| 都 | 2-3 | 1 |
| 住む | 4-6 | 2 |

テキストの末尾では、中のフィルターが取り除いたトークンをトークナイザーが知らないので、フィールドの次の値との間は空きません。トークナイザーの後に置いた [`LinderaTokenFilter`](filters.md) なら空きます。

`new TokenizerBuilder()` は、環境変数 `LINDERA_CONFIG_FILE` が指す設定ファイルのフィルターも加えます。インデックスと検索には同じフィルターが必要なので、この変数が設定されうる環境では、変数を読まない `TokenizerBuilder.fromConfig(Map.of())` から始めてください。factory と [`LinderaJapaneseAnalyzer`](analyzer.md) も、この変数を読みません。

フィルターとその引数は、[Lindera のドキュメント](https://lindera.github.io/lindera/)にあります。

## 語の属性

| 属性 | 値 |
| --- | --- |
| `CharTermAttribute` | トークンの表層形 |
| `OffsetAttribute` | Lucene の文字フィルターを通す前の、元のテキストでのトークンの位置。UTF-16 のコード単位で数えます |
| `PositionIncrementAttribute`、`PositionLengthAttribute` | Lindera が付けた position から求めたもの |
| `LinderaTokenAttribute` | 辞書にある単語の詳細と ID、辞書にない語かどうか。トークナイザーを辞書も渡して作ったときは、その辞書 |

IPADIC の詳細は、4 階層の品詞、活用型、活用形、原形、読み、発音です。

```java
LinderaTokenAttribute token = stream.addAttribute(LinderaTokenAttribute.class);
// After incrementToken():
String partOfSpeech = token.getDetails().get(0);
boolean unknown = token.isUnknown();
```

## 制限

- トークナイザーは、最初の語を出す前に、入力をすべてメモリに読み込みます。
- 空白は語になりません。
- 対になっていないサロゲートは文字ではないので、U+FFFD として解析します。offset は変わりません。
