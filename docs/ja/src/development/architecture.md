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
| `LinderaCharFilterFactory.java`、`LinderaTokenFilterFactory.java` | フィルターの factory です。作るすべてのフィルターのために Lindera のフィルターを 1 つ持ちます |
| `LinderaJapaneseAnalyzer.java` | 日本語用の `Analyzer` です。Lindera のフィルターを 1 つの Lindera のトークナイザーに組み込み、ネイティブライブラリの呼び出しをテキストごとに 1 回にします。停止タグの語は Java で取り除きます。Lindera のトークナイザーは、テキストの末尾で取り除いたトークンの数を伝えないためです |
| `tokenattributes/LinderaTokenAttribute.java`、`LinderaTokenAttributeImpl.java` | Lindera のトークンと、`LinderaTokenFilter` が必要とする辞書を持つ属性 |
| `META-INF/services/org.apache.lucene.analysis.*Factory` | SPI に factory を登録する行 |

どれも `src/main/` の下の、パッケージ `dev.lindera.lucene.analysis` にあります。

## ネイティブメモリ

辞書と Lindera のトークナイザーは、ネイティブメモリにあります。`LinderaTokenizer` は、渡された Lindera のトークナイザーを閉じません。2 つのフィルターも同じです。Lucene の factory には `close` がないので、factory が持つ分は、どこからも参照されなくなったとガベージコレクターが判断した後に、lindera-java が解放します。`LinderaJapaneseAnalyzer` には `close` があり、Lindera のトークナイザーを解放します。

## 小文字化

インデックスの語と `Analyzer.normalize` の語は、同じでなければなりません。`normalize` は、辞書を必要とする Lindera のトークンフィルターを動かせません。そのため `LinderaJapaneseAnalyzer` は、どちらにも Lucene の `LowerCaseFilter` を使います。2 つの小文字化は、すべての文字で同じではありません。`İ` を、Lindera は 2 文字に、Lucene は `i` にします。
