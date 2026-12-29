# Analyzer

analyzer は、インデックスとクエリのために、テキストから語を作ります。言語ごとに 1 つずつあり、辞書があればそのまま使えます。

| analyzer | テキスト | 辞書 |
| --- | --- | --- |
| `LinderaJapaneseAnalyzer` | 日本語 | IPADIC |
| `LinderaKoreanAnalyzer` | 韓国語 | ko-dic |
| `LinderaChineseAnalyzer` | 中国語 | CC-CEDICT か Jieba |

```java
Analyzer analyzer;
try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic")) {
  analyzer = new LinderaJapaneseAnalyzer(dictionary);
}
```

ほかの 2 つも同じように作ります。analyzer は辞書のうち必要なものを持ち続けるので、辞書は analyzer を作ったらすぐに閉じられます。analyzer はネイティブのトークナイザーを持つので、使うインデックスがなくなったら閉じてください。

[検索](search.md)に、この analyzer でインデックスを作って検索するプログラムが、言語ごとにあります。

## 処理の内容

| 処理 | 日本語 | 韓国語 | 中国語 |
| --- | --- | --- | --- |
| 文字を正規化する | NFKC | NFKC。ただし、[ハングルの字母](#韓国語)を除く | NFKC |
| 分かち書きする | 複合語を分割するモード `decompose` | モード `normal` | モード `normal` |
| 語の形を変える | 原形にし、長いカタカナ語の末尾の長音記号を取り除く | 複合語と活用した語を部分に分け、漢字の語をハングルにする | |
| 決まった品詞の語を取り除く | Lucene の `JapaneseAnalyzer` が取り除く品詞 | Lucene の `KoreanAnalyzer` が取り除く品詞 | |
| 句読点や記号だけの語を取り除く | する | する | する |
| 英字を小文字にする | する | する | する |
| 停止語を取り除く | 渡したとき | 渡したとき | 渡したとき |

取り除いた所は position が空くので、フレーズクエリはそこをまたいで一致しません。

前方一致のクエリの語のように解析しない語には、最初の処理と小文字化だけをかけます。

## 日本語

| 処理 | フィルター | 例 |
| --- | --- | --- |
| 英字とカタカナの幅を揃える | Lindera の `unicode_normalize`（NFKC） | Ｌｕｃｅｎｅ → Lucene、ﾎﾃﾙ → ホテル |
| 分かち書きし、複合語を分割する | | 関西国際空港 → 関西 / 国際 / 空港 |
| 活用した語を原形にする | Lindera の `japanese_base_form` | 飲ん → 飲む |
| 4 文字以上のカタカナ語の末尾の長音記号を取り除く | Lindera の `japanese_katakana_stem` | サーバー → サーバ |
| 決まった品詞の語を取り除く | analyzer が持つ、Lindera の `japanese_stop_tags` と同じ働きのフィルター | で、を |
| 句読点や記号だけの語を取り除く | `LinderaPunctuationFilter` | 。、（ |
| 英字を小文字にする | Lucene の `LowerCaseFilter` | Lucene → lucene |

「関西国際空港でコーヒーを飲んでいる」の語は、「関西」「国際」「空港」「コーヒ」「飲む」「いる」です。

処理は Lucene の `JapaneseAnalyzer` と同じ並びで、違いは 3 つあります。

- 停止語は、渡さないかぎり取り除きません。
- 最初の処理が NFKC なので、「㍿」を「株式会社」にするなど、より多くの文字を変えます。
- 句読点や括弧の所は position が空きます。

## 韓国語

| 処理 | フィルター | 例 |
| --- | --- | --- |
| ハングルの字母のほかの文字を正規化する | Lindera の `mapping` と `unicode_normalize`。2 つを合わせたものが [`linderaKoreanNormalize`](filters.md#名前の一覧) | Ｌｕｃｅｎｅ → Lucene、㎞ → km |
| 分かち書きする | | 김치를 → 김치 / 를 |
| 複合語と活用した語を、その部分に分ける | Lindera の `korean_decompound` | 서울특별시 → 서울 / 특별 / 시、갔 → 가 / 았 |
| 漢字の語を、ハングルの読みにする | Lindera の `korean_reading_form` | 民國 → 민국 |
| 決まった品詞の語を取り除く | analyzer が持つ、Lindera の `korean_stop_tags` と同じ働きのフィルター | 를、에서、았 |
| 句読点や記号だけの語を取り除く | `LinderaPunctuationFilter` | .、· |
| 英字を小文字にする | Lucene の `LowerCaseFilter` | Lucene → lucene |

「서울특별시에서 김치를 먹었다」の語は、「서울」「특별」「시」「김치」「먹」です。

処理は Lucene の `KoreanAnalyzer` と同じ並びで、違いは 3 つあります。

- 最初の処理は、`KoreanAnalyzer` にはありません。NFKC ですが、単独で書かれたハングルの字母は変えません。NFKC は「ㅋ」を別の文字にするので、感嘆詞として取り除かれるはずの「ㅋㅋㅋ」が、辞書にない語になります。ここでは「ㅋ」をそのまま残し、半角の形は「ㅋ」にします。また、「서울ㆍ부산」のように語の間に書く字母「ㆍ」は、中黒の「·」にします。`KoreanAnalyzer` も、この字母を句読点として扱います。空白に見える文字、ハングルフィラー（U+3164）は、空白にします。
- 句読点や括弧の所は position が空きます。
- 分かち書きは Lindera がするので、所によって語が違います。ウィキペディアの 5 つの記事（159,278 文字）では、`KoreanAnalyzer` の 46,109 語のうち 46,057 語が、offset も含めて同じでした。

漢字の語のうち約 7,900 は、ko-dic に互換漢字の形でしかありません。たとえば「樂」を U+F914 で書いた語です。最初の処理がこの文字を普通の U+6A02 にするので、こうした語は 1 つの語として見つかりません。U+F914 で書いた「樂園」は、「낙원」ではなく「樂」と「원」になります。

読みは ko-dic のもので、ハングルの語にもあります。その中には誤りが少しあり、たとえば「웨이」は、末尾に空白の付いた「웨이 」になります。`KoreanAnalyzer` でも同じ語になります。

## 中国語

| 処理 | フィルター | 例 |
| --- | --- | --- |
| 英字の幅を揃える | Lindera の `unicode_normalize`（NFKC） | Ｌｕｃｅｎｅ → Lucene |
| 分かち書きする | | 我在图书馆 → 我 / 在 / 图书馆 |
| 句読点や記号だけの語を取り除く | `LinderaPunctuationFilter` | 。、《 |
| 英字を小文字にする | Lucene の `LowerCaseFilter` | Lucene → lucene |

「他在北京的图书馆，看Ｌｕｃｅｎｅ。」の語は、「他」「在」「北京」「的」「图书馆」「看」「lucene」です。

語の長さは辞書で決まります。CC-CEDICT には「图书馆」のような長い語があり、Jieba では「图书」と「馆」に分かれます。

Lucene の `SmartChineseAnalyzer` とは、次の点が違います。

- 英語の語を語幹にしません。「dogs」は「dog」にならず、「dogs」のままです。
- 辞書にあれば、繁体字の語も 1 つの語になります。CC-CEDICT では「計算機」は 1 語ですが、`SmartChineseAnalyzer` は 3 つの文字に分けます。

繁体字と簡体字は、どちらの analyzer も揃えません。「計算機」で「计算机」は見つかりません。

## 設定を変える

どの analyzer にも、もう 1 つのコンストラクターがあります。ユーザー辞書（なければ `null`）と、次のものを受け取ります。

| analyzer | モード | 取り除く品詞 | 停止語 |
| --- | --- | --- | --- |
| `LinderaJapaneseAnalyzer` | 受け取る | 受け取る | 受け取る |
| `LinderaKoreanAnalyzer` | 受け取らない。複合語は `korean_decompound` が分割する | 受け取る | 受け取る |
| `LinderaChineseAnalyzer` | 受け取る | 受け取らない。CC-CEDICT に品詞がない | 受け取る |

```java
Analyzer analyzer =
    new LinderaJapaneseAnalyzer(
        dictionary,
        null,
        Mode.DECOMPOSE,
        LinderaJapaneseAnalyzer.getDefaultStopTags(),
        new CharArraySet(List.of("いる"), false));
```

これで、上の日本語のテキストから「いる」が出なくなります。中国語で、検索の役に立たない語を取り除くには、次のようにします。

```java
Analyzer analyzer =
    new LinderaChineseAnalyzer(
        dictionary, null, Mode.NORMAL, new CharArraySet(List.of("的", "了", "在"), false));
```

停止語は、インデックスに入る語と比べるので、小文字で書きます。日本語では、原形で、末尾の長音記号のない形で書きます。韓国語では、分けた後の部分をハングルで書きます。

品詞のタグは、IPADIC や ko-dic など、使う辞書のものです。ほかの辞書では、その辞書のタグを渡してください。

## 処理を選ぶ

それ以外の変更をするときは、[フィルター](filters.md)を並べて analyzer を作ります。次の `CustomAnalyzer` の語と position は、その言語の analyzer と同じです。行を足す、消す、置き換えると、その処理が変わります。

日本語:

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

たとえば `linderaJapaneseKatakanaStem` の行を消すと、「コーヒー」はそのまま残ります。

韓国語:

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .addCharFilter("linderaKoreanNormalize")
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ko-dic")
        .addTokenFilter("linderaKoreanDecompound")
        .addTokenFilter("linderaKoreanReadingForm")
        .addTokenFilter("linderaKoreanStopTags")
        .addTokenFilter("linderaPunctuation")
        .addTokenFilter("lowercase")
        .build();
```

中国語:

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .addCharFilter("linderaUnicodeNormalize")
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-cc-cedict")
        .addTokenFilter("linderaPunctuation")
        .addTokenFilter("lowercase")
        .build();
```

違いは 2 つあります。言語ごとの analyzer は、Lindera のフィルターが複数あるときに速くなります。Lindera の処理をまとめて、[ネイティブライブラリの 1 回の呼び出し](filters.md#多くのフィルターを使う)で済ませるためです。また、「㍿」のように最初の処理が複数の語にする文字では、offset が違うことがあります（[制限](filters.md#制限)を参照）。
