# lindera-lucene

[English](https://lindera.github.io/lindera-lucene/)

lindera-lucene は、日本語、韓国語、中国語の形態素解析器 [Lindera](https://github.com/lindera/lindera) でテキストを分かち書きする、[Apache Lucene](https://lucene.apache.org/) の analysis コンポーネントです。Lucene と、Lindera の Java バインディングである lindera-java（`dev.lindera:lindera`）をつなぐ薄い層で、分かち書きは Lindera が Lindera の辞書で行います。

```java
Analyzer analyzer =
    CustomAnalyzer.builder()
        .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
        .build();
```

## コンポーネント

| コンポーネント | Lucene の型 | SPI の名前 | 状況 |
| --- | --- | --- | --- |
| `LinderaTokenizer` | `Tokenizer` | `lindera` | 利用できます |
| `LinderaTokenAttribute` | `Attribute` | なし | 利用できます |
| `LinderaCharFilter` | `CharFilter` | 未定 | 予定（[#1](https://github.com/lindera/lindera-lucene/issues/1)） |
| `LinderaTokenFilter` | `TokenFilter` | 未定 | 予定（[#1](https://github.com/lindera/lindera-lucene/issues/1)） |
| `LinderaAnalyzer` | `Analyzer` | なし | 予定（[#1](https://github.com/lindera/lindera-lucene/issues/1)） |

フィルターができるまでは、Lindera のフィルターを Lindera のトークナイザーの中で動かせます。手順は [Lindera のフィルター](guide/tokenizer.md#lindera-のフィルター)にあります。

## 動作環境

| | 対応するもの |
| --- | --- |
| Java | 21 以降。CI は 21 と 25 を、毎週の実行では最新のリリースもテストします |
| Lucene | 10。10.6.1 でビルドし、テストしています |
| Lindera | 7.4.3 |
| プラットフォーム | Linux（glibc）、macOS、Windows の、それぞれ x86_64 と ARM64。lindera-java の jar がネイティブライブラリを持つものです |

## 読むページ

| 目的 | ページ |
| --- | --- |
| プロジェクトにライブラリを加える、辞書を手に入れる | [インストール](guide/installation.md) |
| テキストを解析する | [クイックスタート](guide/quickstart.md) |
| 複合語を分割する、単語を加える、語の品詞を読む | [トークナイザー](guide/tokenizer.md) |
| エラーや警告の意味を調べる | [トラブルシューティング](guide/troubleshooting.md) |
| ライブラリそのものを変更する | 開発者ガイドの最初のページの[ビルド](development/build.md) |

## ライセンス

lindera-lucene は [Apache License 2.0](https://github.com/lindera/lindera-lucene/blob/main/LICENSE) で公開しています。辞書のライセンスは辞書ごとに異なります。
