# 構成

lindera-lucene は 2 つのライブラリの間の層で、解析の処理は持ちません。

| 層 | 持つもの |
| --- | --- |
| Rust の Lindera | 辞書、分かち書き、フィルター |
| lindera-java（`dev.lindera:lindera`） | JNI を通した Lindera の Java の API と、ネイティブライブラリ。Lucene には依存しません |
| lindera-lucene | lindera-java を包む Lucene の型 |

Lindera のすべてのバインディングで使える機能は、Lindera か lindera-java に置きます。ここに置くのは、Lucene の型が必要なものだけです。`TokenStream` のライフサイクル、属性、SPI の factory がそれにあたります。

## ファイル

| ファイル | 内容 |
| --- | --- |
| `LinderaTokenizer.java` | `Tokenizer` です。`reset()` が入力を読み、lindera-java の 1 回の呼び出しですべてを分かち書きします。`incrementToken()` はトークンを 1 つずつ属性に写します |
| `LinderaTokenizerFactory.java` | `TokenizerFactory` です。引数を読み、辞書を読み込み、作るすべてのトークナイザーのために Lindera のトークナイザーを 1 つ持ちます |
| `LinderaCharFilter.java` | `CharFilter` です。最初の `read()` が入力を読み、1 回の呼び出しですべてにフィルターをかけます。`correct()` は offset を元のテキストに戻します |
| `LinderaTokenFilter.java` | `TokenFilter` です。最初の `incrementToken()` が入力のトークンをすべて読み、属性から Lindera のトークンを作り、1 回の呼び出しでフィルターをかけます |
| `AbstractLinderaCharFilterFactory.java`、`AbstractLinderaTokenFilterFactory.java`、`AbstractLinderaTagsFilterFactory.java` | フィルターの factory に共通の処理です。それぞれの Lindera のフィルターを作り、factory が作るすべてのフィルターのために持ちます。最後のものは品詞のファイルを読みます |
| `LinderaCharFilterFactory.java`、`LinderaTokenFilterFactory.java` | どのフィルターにも使える、`lindera` という名前の factory |
| そのほかの `Lindera*FilterFactory.java` | 専用の名前があるフィルターごとの factory です。名前と引数だけを持ちます |
| `LinderaPunctuationFilter.java` | Lindera のものではない、ただ 1 つのフィルター |
| `KoreanNormalization.java` | 韓国語のテキストを正規化する 2 つの Lindera のフィルターです。analyzer と `linderaKoreanNormalize` が使います。文字の対応表は `java.text.Normalizer` から作ります |
| `LinderaDefaults.java` | analyzer と factory が共に使う引数の値と、Lucene の analyzer が取り除く品詞 |
| `AbstractLinderaAnalyzer.java` | analyzer に共通の処理です。言語ごとの Lindera のフィルターを 1 つの Lindera のトークナイザーに組み込み、ネイティブライブラリの呼び出しをテキストごとに 1 回にします。停止タグ、句読点、小文字化、停止語は Java で処理します。停止タグを Lindera に任せないのは、テキストの末尾で取り除いたトークンの数を伝えないためです |
| `LinderaJapaneseAnalyzer.java`、`LinderaKoreanAnalyzer.java`、`LinderaChineseAnalyzer.java` | 言語ごとの `Analyzer` です。その言語の Lindera のフィルター、既定値、コンストラクターを持ちます |
| `tokenattributes/LinderaTokenAttribute.java`、`LinderaTokenAttributeImpl.java` | Lindera のトークンと、`LinderaTokenFilter` が必要とする辞書を持つ属性 |
| `META-INF/services/org.apache.lucene.analysis.*Factory` | SPI に factory を登録する行 |

どれも `src/main/` の下の、パッケージ `dev.lindera.lucene.analysis` にあります。

## Lindera に新しいフィルターができたら

新しいフィルターは、`lindera` という名前ですぐに使えます。専用の名前を付けるには、次のようにします。

1. `LinderaJapaneseKanaFilterFactory` のようなクラスを足します。名前は、クラス名から `FilterFactory` か `CharFilterFactory` を除いたものです。Lucene の SPI は、クラス自身のフィールド `NAME` から名前を 1 つだけ見つけるので、名前ごとにクラスが要ります。
2. 普通の引数を付けます。その言語の analyzer、同じ働きをする Lucene のフィルター、Lindera のどれかに既定値があれば、それを既定値にします。切り替えの値は `true` と `false` だけを受け取り、品詞はファイルで受け取ります。
3. `META-INF/services/`、`TestLinderaNamedFactories.java` の表（足さないとテストが失敗します）、両方の言語の[名前の一覧](../guide/filters.md#名前の一覧)に足します。

`length` のように Lucene にもあるフィルターには、名前を付けません。

## ネイティブメモリ

辞書と Lindera のトークナイザーは、ネイティブメモリにあります。`LinderaTokenizer` は、渡された Lindera のトークナイザーを閉じません。2 つのフィルターも同じです。Lucene の factory には `close` がないので、factory が持つ分は、どこからも参照されなくなったとガベージコレクターが判断した後に、lindera-java が解放します。言語ごとの analyzer には `close` があり、Lindera のトークナイザーを解放します。

## 小文字化

インデックスの語と `Analyzer.normalize` の語は、同じでなければなりません。`normalize` は、辞書を必要とする Lindera のトークンフィルターを動かせません。そのため言語ごとの analyzer は、どちらにも Lucene の `LowerCaseFilter` を使います。2 つの小文字化は、すべての文字で同じではありません。`İ` を、Lindera は 2 文字に、Lucene は `i` にします。
