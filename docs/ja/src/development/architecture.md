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
| `tokenattributes/LinderaTokenAttribute.java`、`LinderaTokenAttributeImpl.java` | Lindera のトークンを持つ属性 |
| `META-INF/services/org.apache.lucene.analysis.TokenizerFactory` | SPI に factory を登録する行 |

どれも `src/main/` の下の、パッケージ `dev.lindera.lucene.analysis` にあります。

## ネイティブメモリ

辞書と Lindera のトークナイザーは、ネイティブメモリにあります。`LinderaTokenizer` は、渡された Lindera のトークナイザーを閉じません。Lucene の factory には `close` がないので、`LinderaTokenizerFactory` が持つ分は、どこからも参照されなくなったとガベージコレクターが判断した後に、lindera-java が解放します。
