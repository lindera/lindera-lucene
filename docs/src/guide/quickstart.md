# Quick Start

`examples/Tokenize.java` of the repository analyzes a text with a `CustomAnalyzer`, and prints each term with its offsets, its position increment and its details from the dictionary:

```java
{{#include ../../../examples/Tokenize.java:example}}
```

To run it, build the library, and write the classpath of its dependencies to a file:

```shell
./mvnw verify
./mvnw -q dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
```

The tests leave IPADIC in `target/dictionaries/lindera-ipadic`:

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

A second argument is the text:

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

On Windows, the separator of the classpath is `;`.
