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

import dev.lindera.Dictionary;
import dev.lindera.Mode;
import dev.lindera.UserDictionary;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.util.BytesRef;

public class TestLinderaChineseAnalyzer extends LinderaAnalyzerTestCase {
  @Override
  String dictionaryPath() {
    return LinderaTestDictionary.ccCedictPath();
  }

  @Override
  Analyzer create(Dictionary dictionary) {
    return new LinderaChineseAnalyzer(dictionary);
  }

  @Override
  CustomAnalyzer custom() throws IOException {
    return CustomAnalyzer.builder()
        .addCharFilter("linderaUnicodeNormalize")
        .withTokenizer("lindera", "dictionary", dictionaryPath())
        .addTokenFilter("linderaPunctuation")
        .addTokenFilter("lowercase")
        .build();
  }

  @Override
  List<String> texts() {
    return List.of(
        "“我”昨天在（北京）的图书馆看书！？　Ｌｕｃｅｎｅ＋計算機…《》、。",
        "一不做，二不休",
        "２０２６年㋋１２㏠",
        "北京",
        "的",
        "，",
        "。",
        "Ａ",
        "図",
        "(",
        "😀",
        " ");
  }

  private Analyzer analyzer(Mode mode, CharArraySet stopWords) {
    try (Dictionary dictionary = Dictionary.load(dictionaryPath())) {
      return new LinderaChineseAnalyzer(dictionary, null, mode, stopWords);
    }
  }

  public void testDefaults() throws IOException {
    try (Analyzer analyzer = analyzer()) {
      assertAnalyzesTo(
          analyzer,
          "我在北京的图书馆，看Ｌｕｃｅｎｅ。",
          new String[] {"我", "在", "北京", "的", "图书馆", "看", "lucene"},
          new int[] {0, 1, 2, 4, 5, 9, 10},
          new int[] {1, 2, 4, 5, 8, 10, 16},
          new int[] {1, 1, 1, 1, 1, 2, 1});
      // The words of traditional characters stay in them.
      assertAnalyzesTo(analyzer, "計算機與资讯", new String[] {"計算機", "與", "资讯"});
      assertAnalyzesTo(analyzer, "，。《》！", new String[0]);
    }
  }

  /** What is removed at the end counts in the positions, for the next value of the field. */
  public void testRemoved() throws IOException {
    try (Analyzer analyzer = analyzer();
        TokenStream stream = analyzer.tokenStream("field", "北京。")) {
      assertTokenStreamContents(
          stream,
          new String[] {"北京"},
          new int[] {0},
          new int[] {2},
          null,
          new int[] {1},
          new int[] {1},
          3,
          1,
          null,
          true,
          null);
    }
    assertTrue(findsPhrase("北京上海", "北京上海"));
    assertFalse(findsPhrase("北京上海", "北京，上海"));
    assertFalse(findsPhrase("北京上海", "北京。", "上海"));
  }

  public void testMode() throws IOException {
    try (Analyzer analyzer = analyzer(Mode.DECOMPOSE, CharArraySet.EMPTY_SET)) {
      assertAnalyzesTo(analyzer, "北京大学图书馆", new String[] {"北京", "大学", "图书", "馆"});
    }
    try (Analyzer analyzer = analyzer()) {
      assertAnalyzesTo(analyzer, "北京大学图书馆", new String[] {"北京大学", "图书馆"});
    }
  }

  /** The stop words are compared with the terms of the index. */
  public void testStopWords() throws IOException {
    CharArraySet stopWords = new CharArraySet(List.of("的", "在", "the"), false);
    try (Analyzer analyzer = analyzer(Mode.NORMAL, stopWords)) {
      assertAnalyzesTo(
          analyzer,
          "Ｔｈｅ我在北京的图书馆",
          new String[] {"我", "北京", "图书馆"},
          new int[] {3, 5, 8},
          new int[] {4, 7, 11},
          new int[] {2, 2, 2});
    }
  }

  public void testUserDictionary() throws IOException {
    Path csv = createTempFile("userdic", ".csv");
    Files.writeString(csv, "看书馆,*,kan4 shu1 guan3\n");
    Analyzer analyzer;
    try (Dictionary dictionary = Dictionary.load(dictionaryPath());
        UserDictionary userDictionary = UserDictionary.loadFor(csv.toString(), dictionary)) {
      analyzer =
          new LinderaChineseAnalyzer(
              dictionary, userDictionary, Mode.NORMAL, CharArraySet.EMPTY_SET);
    }
    try (analyzer) {
      assertAnalyzesTo(analyzer, "我在看书馆", new String[] {"我", "在", "看书馆"});
    }
    try (Analyzer without = analyzer()) {
      assertAnalyzesTo(without, "我在看书馆", new String[] {"我", "在", "看书", "馆"});
    }
  }

  /** A query term that is not tokenized gets the characters and the lower case of the index. */
  public void testNormalize() throws IOException {
    try (Analyzer analyzer = analyzer()) {
      assertEquals(new BytesRef("lucene"), analyzer.normalize("field", "Ｌｕｃｅｎｅ"));
      assertEquals(new BytesRef("北京"), analyzer.normalize("field", "北京"));
    }
  }
}
