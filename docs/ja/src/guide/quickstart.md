# クイックスタート

リポジトリの `examples/Tokenize.java` は、`CustomAnalyzer` でテキストを解析し、語ごとに、offset、position increment、辞書の詳細を出力します。

```java
{{#include ../../../../examples/Tokenize.java:example}}
```

動かすには、ライブラリをビルドし、依存のクラスパスをファイルに書き出します。

```shell
./mvnw verify
./mvnw -q dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
```

テストを流すと、`target/dictionaries/lindera-ipadic` に IPADIC が残ります。

```shell
java --enable-native-access=ALL-UNNAMED \
  -cp "target/classes:$(cat target/classpath.txt)" \
  examples/Tokenize.java target/dictionaries/lindera-ipadic
```

```text
関西国際空港	0-6	+1	名詞,固有名詞,組織,*,*,*,関西国際空港,カンサイコクサイクウコウ,カンサイコクサイクーコー
限定	6-8	+1	名詞,サ変接続,*,*,*,*,限定,ゲンテイ,ゲンテイ
トートバッグ	8-14	+1	名詞,一般,*,*,*,*,*,*,*
```

2 つ目の引数でテキストを渡せます。

```shell
java --enable-native-access=ALL-UNNAMED \
  -cp "target/classes:$(cat target/classpath.txt)" \
  examples/Tokenize.java target/dictionaries/lindera-ipadic 東京都に住む
```

```text
東京	0-2	+1	名詞,固有名詞,地域,一般,*,*,東京,トウキョウ,トーキョー
都	2-3	+1	名詞,接尾,地域,*,*,*,都,ト,ト
に	3-4	+1	助詞,格助詞,一般,*,*,*,に,ニ,ニ
住む	4-6	+1	動詞,自立,*,*,五段・マ行,基本形,住む,スム,スム
```

Windows では、クラスパスの区切りは `;` です。
