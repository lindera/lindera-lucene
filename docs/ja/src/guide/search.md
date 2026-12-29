# 検索

このページのプログラムは、3 つのテキストのインデックスを Lucene で作り、検索します。日本語、韓国語、中国語のものが 1 つずつ、リポジトリの `examples/` にあります。違うのは、テキストと analyzer だけです。

語が一致するように、インデックスとクエリには同じ analyzer を使います。そのため、`IndexWriterConfig` と `QueryBuilder` に同じものを渡しています。

ライブラリをビルドし、クラスパスを書き出すコマンドは、[クイックスタート](quickstart.md)にあります。テストを流すと、3 つの辞書が `target/dictionaries` に残ります。

## 日本語

[`LinderaJapaneseAnalyzer`](analyzer.md) は、IPADIC の辞書があればそのまま使えます。プログラムの全体です。

```java
{{#include ../../../../examples/SearchJapanese.java:example}}
```

次のように動かします。

```shell
java --enable-native-access=ALL-UNNAMED \
  -cp "target/classes:$(cat target/classpath.txt)" \
  examples/SearchJapanese.java target/dictionaries/lindera-ipadic
```

```text
東京の図書館で本を読みました。 [東京, 図書館, 本, 読む]
冷たいコーヒーを飲んだ。 [冷たい, コーヒ, 飲む]
図書館のｻｰﾊﾞｰが止まった！ [図書館, サーバ, 止まる]
Search for 読む
  東京の図書館で本を読みました。
Search for サーバ
  図書館のｻｰﾊﾞｰが止まった！
Search for 図書館
  図書館のｻｰﾊﾞｰが止まった！
  東京の図書館で本を読みました。
```

テキストの行には、その語が並びます。「読む」で「読みました」が見つかるのは、どちらも原形の「読む」になるためです。「サーバ」で「ｻｰﾊﾞｰ」が見つかるのは、カタカナを全角にし、末尾の長音記号を取り除くためです。辞書の後の引数で、別のクエリを渡せます。

## 韓国語

辞書は ko-dic です。`CustomAnalyzer` に、韓国語の[フィルター](filters.md)を並べます。`examples/SearchKorean.java` の analyzer です。

```java
{{#include ../../../../examples/SearchKorean.java:analyzer}}
```

次のように動かします。

```shell
java --enable-native-access=ALL-UNNAMED \
  -cp "target/classes:$(cat target/classpath.txt)" \
  examples/SearchKorean.java target/dictionaries/lindera-ko-dic
```

```text
서울의 도서관에서 책을 읽었다. [서울, 도서, 관, 책, 읽]
시원한 커피를 마셨습니다. [시원, 커피, 마시]
서울특별시에서 김치를 먹었다! [서울, 특별, 시, 김치, 먹]
Search for 읽다
  서울의 도서관에서 책을 읽었다.
Search for 마시다
  시원한 커피를 마셨습니다.
Search for 서울
  서울의 도서관에서 책을 읽었다.
  서울특별시에서 김치를 먹었다!
```

`linderaKoreanDecompound` が「서울특별시」を「서울」「특별」「시」に分けるので、「서울」で見つかります。「마셨」のように活用した語も、語幹の「마시」と語尾に分け、`linderaKoreanStopTags` が語尾を取り除きます。そのため、「마시다」で「마셨습니다」が見つかります。

## 中国語

Lindera には、中国語の辞書が CC-CEDICT と Jieba の 2 つあります。ここでは、簡体字と繁体字の語がある CC-CEDICT を使います。`examples/SearchChinese.java` の analyzer です。

```java
{{#include ../../../../examples/SearchChinese.java:analyzer}}
```

次のように動かします。

```shell
java --enable-native-access=ALL-UNNAMED \
  -cp "target/classes:$(cat target/classpath.txt)" \
  examples/SearchChinese.java target/dictionaries/lindera-cc-cedict
```

```text
我昨天在北京的图书馆看书。 [我, 昨天, 北京, 图书馆, 看书]
他喜欢喝咖啡。 [他, 喜欢, 喝, 咖啡]
北京的冬天很冷！ [北京, 冬天, 冷]
Search for 图书馆
  我昨天在北京的图书馆看书。
Search for 北京
  北京的冬天很冷！
  我昨天在北京的图书馆看书。
Search for 喝咖啡
  他喜欢喝咖啡。
```

トークナイザーが、空白のないテキストから語を見つけます。`stop` は Lucene のフィルターです。そのファイル `examples/stopwords_zh.txt` には、「的」「了」「在」「很」を 1 行に 1 つずつ書いてあります。`CustomAnalyzer.builder(Path)` には、ファイルのあるディレクトリを渡します。パスは作業ディレクトリから始まるので、このプログラムはリポジトリのルートで動かしてください。

## vector モジュールの警告

検索すると、次の警告が出ることがあります。Lindera ではなく Lucene の警告です。ベクトル検索の速さについてのもので、結果は変わりません。

```text
WARNING: Java vector incubator module is not readable. For optimal vector performance, pass '--add-modules jdk.incubator.vector' to enable Vector API.
```
