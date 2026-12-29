# フィルター

Lindera には独自のフィルターがあります。文字フィルターは、分かち書きの前にテキストを変えます。トークンフィルターは、トークンを変え、つなぎ、分け、取り除きます。どれも Lucene のコンポーネントとして、`CustomAnalyzer` に名前で渡せます。

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .addCharFilter("linderaUnicodeNormalize")
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .addTokenFilter("linderaJapaneseBaseForm")
        .addTokenFilter("linderaJapaneseStopTags")
        .build();
```

「ﾎﾃﾙに泊まった」の結果は次のとおりです。

| 語 | offset | position increment | フィルターがしたこと |
| --- | --- | --- | --- |
| ホテル | 0-3 | 1 | `linderaUnicodeNormalize` が半角カタカナを全角にしました |
| 泊まる | 4-7 | 2 | `linderaJapaneseBaseForm` が「泊まっ」を原形にしました。`linderaJapaneseStopTags` が、前の助詞「に」と後の「た」を取り除きました。「に」の所は position が空きます |

## 名前の一覧

名前は、対象の言語（1 つの言語のためのフィルターのとき）と、することを表します。必須でない引数を省くと、[その言語の analyzer](analyzer.md) と同じ値か、同じ働きをする Lucene のフィルターの既定値になります。どちらもなければ、Lindera の既定値です。

どの言語でも使えるもの:

| 名前 | すること | 引数 |
| --- | --- | --- |
| `linderaUnicodeNormalize`（文字フィルター） | テキストを Unicode の正規化形式に揃えます | `kind`: `nfc`、`nfd`、`nfkc`（既定）、`nfkd` のどれか |
| `linderaPunctuation` | 句読点、記号、空白だけの語を取り除きます。多くの絵文字など、U+FFFF より上の記号は残します | なし |

日本語（IPADIC などの辞書で使います）:

| 名前 | すること | 引数 |
| --- | --- | --- |
| `linderaJapaneseIterationMark`（文字フィルター） | 踊り字を、繰り返す文字に置き換えます（時々 → 時時） | `normalizeKanji`、`normalizeKana`: `true`（既定）か `false` |
| `linderaJapaneseBaseForm` | 活用した語を原形にします（飲ん → 飲む） | なし |
| `linderaJapaneseReadingForm` | 語を読みにします（東京 → トウキョウ） | なし |
| `linderaJapaneseStopTags` | 決まった品詞の語を取り除きます | `tags`: [ファイル](#品詞のファイル)。既定は `LinderaJapaneseAnalyzer` が取り除く品詞で、IPADIC のものです |
| `linderaJapaneseKeepTags` | 決まった品詞の語だけを残します | `tags`（必須） |
| `linderaJapaneseCompoundWord` | 決まった品詞の語が続くとき、1 つにつなぎます | `tags`（必須）。`newTag`: つないだ語の品詞。既定は `複合語` |
| `linderaJapaneseNumber` | 数を表す語を算用数字にします（十 → 10） | `tags`: 対象にする品詞。既定ではすべての語 |
| `linderaJapaneseKatakanaStem` | カタカナ語の末尾の長音記号を取り除きます（サーバー → サーバ） | `min`: 文字の数がこれより多い語だけを変えます。既定は `3` |
| `linderaJapaneseKana` | 仮名を片方に揃えます（コーヒー → こーひー） | `kind`（必須）: `hiragana` か `katakana` |
| `linderaJapaneseDependency`、`linderaJapaneseDependencyPair` | 語と、その係り先の語を組にします（頭痛>治す） | [語の組](#語の組)を参照 |

韓国語（ko-dic で使います）:

| 名前 | すること | 引数 |
| --- | --- | --- |
| `linderaKoreanNormalize`（文字フィルター） | テキストを NFKC に揃えます。ただし、「ㅋ」のように単独で書かれたハングルの字母は、それを含む語が ko-dic にあるので変えません。語の間の「ㆍ」は中黒に、ハングルフィラー（U+3164）は空白にします。韓国語には、`linderaUnicodeNormalize` ではなくこれを使います | なし |
| `linderaKoreanDecompound` | 複合語と活用した語を、その部分に分けます（서울특별시 → 서울 / 특별 / 시） | `mode`: `discard`（既定）か、[元の語も残す](#重なるトークン) `mixed`。`types`: `Compound`、`Inflect`、`Preanalysis` から、コンマ区切りで選びます。既定はすべて |
| `linderaKoreanReadingForm` | 漢字の語を、ハングルの読みにします（民國 → 민국） | なし |
| `linderaKoreanStopTags` | 決まった品詞の語を取り除きます | `tags`: [ファイル](#品詞のファイル)。既定は Lucene の `KoreanAnalyzer` が取り除く品詞 |
| `linderaKoreanKeepTags` | 決まった品詞の語だけを残します | `tags`（必須） |
| `linderaKoreanCompoundWord` | 決まった品詞の語が続くとき、1 つにつなぎます | `tags`（必須）。`newTag`: つないだ語の品詞。既定は `복합어` |
| `linderaKoreanNumber` | 数を表す語を算用数字にします（만 → 10000） | `tags`: 対象にする品詞。既定は `SN` と `NR` |

韓国語の活用した語の品詞は、`VV+EP` のように部分の品詞をつないだもので、どのフィルターもこれを `VV` とは見なしません。`linderaKoreanDecompound` を先に置いてください。

中国語には、どの言語でも使える 2 つと Lucene のフィルターを使います。句読点は `linderaPunctuation` で、決まった語は Lucene の `stop` で取り除きます。言語ごとのフィルターの並びは、[Analyzer](analyzer.md#処理を選ぶ) にあります。

## 品詞のファイル

`tags` には、UTF-8 のファイルの名前を渡します。コンマ区切りで複数渡せます。ファイルには、1 行に 1 つ品詞を書きます。`#` で始まる行はコメントです。ファイルを置くディレクトリは、`CustomAnalyzer.builder(Path)` に渡します。`builder()` では、クラスパスのリソースとして読みます。

次のファイル `numbers.txt` を使います。

```text
# The numbers of IPADIC
名詞,数
```

この analyzer は、数の桁を 1 つにつなぎます。「一二三円」は「123」と「円」になります。

```java
Analyzer analyzer =
    CustomAnalyzer.builder(Path.of("/path/to/conf"))
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .addTokenFilter("linderaJapaneseCompoundWord", "tags", "numbers.txt")
        .addTokenFilter("linderaJapaneseNumber")
        .build();
```

つないだ語の品詞は `newTag` の値になり、元の語の品詞は残りません。`linderaKoreanNumber` が既定で変えるのは `SN` と `NR` の語だけなので、その前の `linderaKoreanCompoundWord` には `newTag` に `NR` を渡してください。「10만」は 100000 になります。渡さなければ「10만」のままです。

品詞は、辞書にあるとおりに、省略せずに書きます。IPADIC では 4 段までをコンマでつなぎ、値のない段の `*` は書きません。助詞の「に」は `助詞,格助詞,一般` で、`助詞` だけでは一致しません。韓国語のフィルターは、`JKS` のような、語の最初の詳細と比べます。

Lucene の `japanesePartOfSpeechStop` 用のファイルは、コンマではなくハイフンでつなぎます。そのまま渡すと、`助詞-格助詞-一般` のような行は何も取り除かず、エラーにもなりません。

## 語の組

`linderaJapaneseDependency` が、どの文節がどの文節に係るかを調べ、`linderaJapaneseDependencyPair` が、それを語にします。前者には、辞書に合うモデルが必要です。[Lindera のリリース](https://github.com/lindera/lindera/releases)に、IPADIC 用の `lindera-dependency-ipadic-<版>.zip` があります。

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

「頭痛を治す薬を飲んだ。」の語は「頭痛>治す」「治す>薬」「薬>飲む」です。元の語は残らないので、専用のフィールドに使います。`linderaJapaneseDependency` の前には、トークンを変えるフィルターを置かないでください。

`linderaJapaneseDependencyPair` の引数は 3 つです。

| 引数 | 値（最初が既定） |
| --- | --- |
| `form` | `word`。`word_particle` なら「頭痛/を>治す」のように助詞も入れ、助詞のない文節からは何も出しません |
| `compound` | `none`。`dependent` なら、組の前の語を、複合名詞の最後の語だけでなく全体にします。`both` なら、後の語もそうします |
| `compoundNumber` | `keep`。`drop_leading` なら、複合名詞の先頭の数と、その助数詞を除きます |

## Lucene にもあるフィルター

Lindera には、言語によらないフィルターもあります。その多くは、同じ働きのものが Lucene にあります。Lucene のものなら、トークンをネイティブライブラリに渡さずに済みます。

| Lindera のフィルター | Lucene での名前 |
| --- | --- |
| `mapping`（文字フィルター） | `mapping` |
| `regex` | `patternReplace` |
| `length` | `length` |
| `stop_words` | `stop` |
| `keep_words` | `keepWord` |
| `lowercase`、`uppercase` | `lowercase`、`uppercase` |

## Lindera のどのフィルターでも使う

`lindera` という名前は、Lindera のどの文字フィルターでも、どのトークンフィルターでも動かします。トークンフィルターの `mapping` のように、ここに専用の名前がないものにも使えます。`LinderaCharFilterFactory` と `LinderaTokenFilterFactory` の引数は同じです。

| 引数 | 必須 | 値 |
| --- | --- | --- |
| `kind` | はい | `unicode_normalize` や `japanese_base_form` などの、Lindera でのフィルターの名前 |
| `args` | いいえ | フィルターの引数の JSON のオブジェクト。引数が必要なフィルターもあります |

Lucene の factory は文字列しか受け取らないので、引数は JSON で書きます。Java の text block なら、エスケープは要りません。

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

`linderaKoreanDecompound` のモード `mixed` は、複合語を残し、同じ場所にその部分を並べます。ko-dic の辞書で「서울특별시에서」を解析した結果は次のとおりです。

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
