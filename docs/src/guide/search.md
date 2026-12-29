# Search

The programs of this page make an index of three texts with Lucene, and search it. There is one for Japanese, one for Korean and one for Chinese, in `examples/` of the repository. They are the same but for the texts and the analyzer.

The index and the queries need the same analyzer, so that their terms match. For this, `IndexWriterConfig` and `QueryBuilder` get the same one.

[Quick Start](quickstart.md) has the commands that build the library and write the classpath. The tests leave the three dictionaries in `target/dictionaries`.

## Japanese

[`LinderaJapaneseAnalyzer`](analyzer.md) is ready to use with IPADIC. The whole program:

```java
{{#include ../../../examples/SearchJapanese.java:example}}
```

To run it:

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

Each line of a text has its terms. 読む finds 読みました, as both have the base form 読む. サーバ finds ｻｰﾊﾞｰ, as the analyzer makes the katakana full-width and removes the prolonged sound mark at its end. After the dictionary, the program takes queries of your own.

## Korean

With ko-dic, a `CustomAnalyzer` has the [filters](filters.md) for Korean. The analyzer of `examples/SearchKorean.java`:

```java
{{#include ../../../examples/SearchKorean.java:analyzer}}
```

To run it:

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

`linderaKoreanDecompound` splits 서울특별시 into 서울, 특별 and 시, so that 서울 finds it. It also splits an inflected word such as 마셨 into its stem 마시 and an ending, and `linderaKoreanStopTags` removes the ending, so that 마시다 finds 마셨습니다.

## Chinese

Lindera has two dictionaries for Chinese, CC-CEDICT and Jieba. This one is CC-CEDICT, for simplified and traditional characters. The analyzer of `examples/SearchChinese.java`:

```java
{{#include ../../../examples/SearchChinese.java:analyzer}}
```

To run it:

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

The tokenizer finds the words in a text without spaces. `stop` is the filter of Lucene. Its file, `examples/stopwords_zh.txt`, has the words 的, 了, 在 and 很, one on each line, and `CustomAnalyzer.builder(Path)` takes the directory of the file. The path starts at the working directory, so run this program in the root of the repository.

## A warning about the vector module

A search may print this warning, from Lucene and not from Lindera. It is about the speed of vector searches, and the results are the same:

```text
WARNING: Java vector incubator module is not readable. For optimal vector performance, pass '--add-modules jdk.incubator.vector' to enable Vector API.
```
