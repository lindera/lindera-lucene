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

| コンポーネント | Lucene の型 | SPI の名前 | すること |
| --- | --- | --- | --- |
| `LinderaTokenizer` | `Tokenizer` | `lindera` | Lindera の辞書でテキストを分かち書きします |
| `LinderaCharFilter` | `CharFilter` | `lindera` と、`linderaUnicodeNormalize` などの[フィルターごとの名前](guide/filters.md#名前の一覧) | Lindera の文字フィルターを動かします |
| `LinderaTokenFilter` | `TokenFilter` | `lindera` と、`linderaJapaneseBaseForm` などのフィルターごとの名前 | Lindera のトークンフィルターを動かします |
| `LinderaPunctuationFilter` | `TokenFilter` | `linderaPunctuation` | 句読点や記号だけの語を取り除きます |
| `LinderaJapaneseAnalyzer` | `Analyzer` | なし | IPADIC の辞書で、日本語のテキストを検索用に解析します |
| `LinderaKoreanAnalyzer` | `Analyzer` | なし | ko-dic の辞書で、韓国語のテキストを検索用に解析します |
| `LinderaChineseAnalyzer` | `Analyzer` | なし | CC-CEDICT か Jieba の辞書で、中国語のテキストを検索用に解析します |
| `LinderaTokenAttribute` | `Attribute` | なし | 語の、辞書にある詳細を持ちます |

## 動作環境

| | 対応するもの |
| --- | --- |
| Java | 21 以降。CI は 21 と 25 を、毎週の実行では最新のリリースもテストします |
| Lucene | 10。10.6.1 でビルドし、テストしています |
| Lindera | 7.5.0 |
| プラットフォーム | Linux（glibc）、macOS、Windows の、それぞれ x86_64 と ARM64。lindera-java の jar がネイティブライブラリを持つものです |

## 読むページ

| 目的 | ページ |
| --- | --- |
| プロジェクトにライブラリを加える、辞書を手に入れる | [インストール](guide/installation.md) |
| テキストを解析する | [クイックスタート](guide/quickstart.md) |
| 複合語を分割する、単語を加える、語の品詞を読む | [トークナイザー](guide/tokenizer.md) |
| Lindera のフィルターで、文字を正規化する、語を変える、語を取り除く | [フィルター](guide/filters.md) |
| すぐに使える analyzer で、日本語、韓国語、中国語のテキストを解析する | [Analyzer](guide/analyzer.md) |
| 日本語、韓国語、中国語のテキストのインデックスを作り、検索する | [検索](guide/search.md) |
| エラーや警告の意味を調べる | [トラブルシューティング](guide/troubleshooting.md) |
| ライブラリそのものを変更する | 開発者ガイドの最初のページの[ビルド](development/build.md) |

## ライセンス

lindera-lucene は [Apache License 2.0](https://github.com/lindera/lindera-lucene/blob/main/LICENSE) で公開しています。辞書のライセンスは辞書ごとに異なります。
