/*
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package dev.lindera.lucene.analysis;

import java.util.Set;

/**
 * The arguments of the filters of Lindera that the factories and the analyzers use when none are
 * given. Lindera itself has no default for them.
 */
final class LinderaDefaults {
  /** The form of {@code unicode_normalize}. */
  static final String NORMALIZATION = "nfkc";

  /** A katakana word is stemmed when it has more characters than this, as in kuromoji. */
  static final int KATAKANA_STEM_MIN = 3;

  /**
   * The parts of speech of IPADIC that the {@code JapaneseAnalyzer} of Lucene removes
   * (stoptags.txt), as Lindera writes them.
   */
  static final Set<String> JAPANESE_STOP_TAGS =
      Set.of(
          "接続詞",
          "助詞",
          "助詞,格助詞",
          "助詞,格助詞,一般",
          "助詞,格助詞,引用",
          "助詞,格助詞,連語",
          "助詞,接続助詞",
          "助詞,係助詞",
          "助詞,副助詞",
          "助詞,間投助詞",
          "助詞,並立助詞",
          "助詞,終助詞",
          "助詞,副助詞／並立助詞／終助詞",
          "助詞,連体化",
          "助詞,副詞化",
          "助詞,特殊",
          "助動詞",
          "記号",
          "記号,一般",
          "記号,読点",
          "記号,句点",
          "記号,空白",
          "記号,括弧開",
          "記号,括弧閉",
          "その他,間投",
          "フィラー",
          "非言語音");

  /**
   * The parts of speech of ko-dic that the {@code KoreanAnalyzer} of Lucene removes ({@code
   * KoreanPartOfSpeechStopFilter.DEFAULT_STOP_TAGS}).
   */
  static final Set<String> KOREAN_STOP_TAGS =
      Set.of(
          "EP", "EF", "EC", "ETN", "ETM", "IC", "JKS", "JKC", "JKG", "JKO", "JKB", "JKV", "JKQ",
          "JX", "JC", "MAG", "MAJ", "MM", "SP", "SSC", "SSO", "SC", "SE", "XPN", "XSA", "XSN",
          "XSV", "UNA", "NA", "VSV");

  private LinderaDefaults() {}
}
