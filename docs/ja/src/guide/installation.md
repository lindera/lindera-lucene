# インストール

## ライブラリ

Maven では次のように書きます。

```xml
<dependency>
  <groupId>dev.lindera</groupId>
  <artifactId>lindera-lucene</artifactId>
  <version>7.4.3</version>
</dependency>
```

ネイティブライブラリを含む `dev.lindera:lindera` 7.4.3 と、`lucene-core`・`lucene-analysis-common` 10.6.1 も一緒に入ります。

Maven Central に出す最初の版は 7.4.3 です。[Maven Central](https://central.sonatype.com/artifact/dev.lindera/lindera-lucene) に載るまでは、ソースからローカルの Maven リポジトリに入れます。

```shell
git clone https://github.com/lindera/lindera-lucene.git
cd lindera-lucene
./mvnw install -DskipTests
```

## 辞書

ネイティブライブラリは辞書を組み込んでいません。トークナイザーは、ビルド済みの辞書をディレクトリから読み込みます。ビルド済みの辞書は [Lindera のリリース](https://github.com/lindera/lindera/releases)にあります。日本語の辞書 IPADIC なら、次のとおりです。

```shell
curl -LO https://github.com/lindera/lindera/releases/download/v7.4.3/lindera-ipadic-7.4.3.zip
unzip lindera-ipadic-7.4.3.zip -d /path/to
```

辞書はディレクトリ `/path/to/lindera-ipadic` になります。辞書は、lindera-lucene が依存する Lindera と同じ版のものを使います。

## ネイティブアクセス

lindera-java は、ネイティブライブラリを JNI で読み込みます。Java 24 以降は、ネイティブアクセスを有効にしていないと、読み込むときに警告を出します。

```shell
java --enable-native-access=ALL-UNNAMED ...
```
