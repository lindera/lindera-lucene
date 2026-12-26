# ドキュメント

このドキュメントは [mdBook](https://rust-lang.github.io/mdBook/) で作っています。同じページを持つ 2 冊の本です。

| 言語 | ソース | 公開先 |
| --- | --- | --- |
| 英語 | `docs/src` | <https://lindera.github.io/lindera-lucene/> |
| 日本語 | `docs/ja/src` | <https://lindera.github.io/lindera-lucene/ja/> |

API リファレンスはここにはありません。`./mvnw javadoc:javadoc` が doc comment から作ります。

## 変更の確かめ方

CI が使う版の mdBook 0.5.4 を、[リリース](https://github.com/rust-lang/mdBook/releases/tag/v0.5.4)から入れます。そのうえで、本をブラウザで開きます。ページはファイルの変更に追従します。

```shell
mdbook serve docs --open
mdbook serve docs/ja --open
```

## 規則

- 同じ pull request で両方の言語を変えます。ファイル名は同じで、見出しの順も同じにします。
- 新しいページには、両方の `SUMMARY.md` に行が必要です。
- 1 つの説明は 1 か所に書きます。`README.md` はここのページにリンクし、説明を繰り返しません。Lindera の機能は [Lindera のドキュメント](https://lindera.github.io/lindera/)にリンクします。
- プログラムの全体を載せるときは、`examples/` のファイルを、写しではなく `\{{#include ../../../../examples/<ファイル>:example}}` で差し込みます（日本語版のページは英語版より 1 つ深いので、`../` が 1 つ多くなります）。
- コマンドとコードは実行し、その出力を貼ります。
- はじめにのページ（`README.md`）へは `index.md` でリンクします。mdBook はこのページを `index.html` として出し、`README.md` へのリンクを、存在しない `README.html` へのリンクに変えるからです。
- mdBook は、ほかのページと見出しへのリンクを検査しません。ブラウザでたどって確かめます。

## 公開

ワークフロー `deploy-docs.yml` は、`docs/`、`examples/` の Java のファイル、ワークフロー自身を変える pull request で両方の本をビルドし、何も公開しません。pull request が merge されると、`main` から本をビルドし直し、GitHub Pages に公開します。

公開には、リポジトリの設定の「Pages」で、ソースを「GitHub Actions」にしておく必要があります。

mdBook の検索は日本語の単語を見つけないので、日本語の本では検索を切っています。
