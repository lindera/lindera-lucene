# ビルド

ビルドには JDK 21 以降が必要です。Maven は Maven Wrapper の `mvnw` がダウンロードします。

```shell
./mvnw verify
```

ライブラリをコンパイルし、テストを流し、`target/` に jar を作ります。コンパイラーは、警告が 1 つでもあれば失敗します。

| コマンド | make | 行うこと |
| --- | --- | --- |
| `./mvnw verify` | `make test` | ライブラリをビルドし、テストを流します |
| `./mvnw spotless:apply` | `make format` | Java のソースを google-java-format で整形します |
| `./mvnw spotless:check` | `make lint` | 整形で変わるファイルがあれば失敗します |
| `./mvnw javadoc:javadoc` | `make lint` | `target/reports/apidocs/` に Javadoc を作ります。警告が 1 つでもあれば失敗します |
| `./mvnw clean` | `make clean` | `target/` を消します |

google-java-format 2.0.0 にも Java 21 以降が必要なので、1 つの JDK ですべてを行えます。

## 依存

Lindera と Lucene の版は、`pom.xml` のプロパティ `lindera.version` と `lucene.version` です。依存とプラグインの新しい版が出ると、Dependabot が pull request を作ります。Lindera は対象外です。Lindera の新しい版に合わせることは、lindera-lucene の[リリース](release.md)になるためです。
