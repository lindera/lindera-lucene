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

import com.carrotsearch.randomizedtesting.generators.RandomPicks;
import dev.lindera.Dictionary;
import dev.lindera.Mode;
import dev.lindera.TokenizerBuilder;
import dev.lindera.UserDictionary;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.tests.analysis.BaseTokenStreamTestCase;
import org.apache.lucene.tests.util.TestUtil;
import org.apache.lucene.util.BytesRef;

public class TestLinderaJapaneseAnalyzer extends BaseTokenStreamTestCase {

  /** The default analyzer, whose dictionary is closed before it is used. */
  private static LinderaJapaneseAnalyzer analyzer() {
    try (Dictionary dictionary = Dictionary.load(LinderaTestDictionary.path())) {
      return new LinderaJapaneseAnalyzer(dictionary);
    }
  }

  private static LinderaJapaneseAnalyzer analyzer(
      Mode mode, Set<String> stopTags, CharArraySet stopWords) {
    try (Dictionary dictionary = Dictionary.load(LinderaTestDictionary.path())) {
      return new LinderaJapaneseAnalyzer(dictionary, null, mode, stopTags, stopWords);
    }
  }

  public void testDefaults() throws IOException {
    try (LinderaJapaneseAnalyzer analyzer = analyzer()) {
      // Compound words are split, and the particle and the auxiliary verbs removed.
      assertAnalyzesTo(
          analyzer,
          "関西国際空港限定トートバッグを買いました。",
          new String[] {"関西", "国際", "空港", "限定", "トートバッグ", "買う"},
          new int[] {0, 2, 4, 6, 8, 15},
          new int[] {2, 4, 6, 8, 14, 17},
          new int[] {1, 1, 1, 1, 1, 2});
      // Full-width letters and half-width katakana, the lower case, and the katakana stem; the
      // offsets are those of the text, for each part of a character that became several words.
      assertAnalyzesTo(
          analyzer,
          "㍿のＳｅａｒｃｈｻｰﾊﾞｰが動いている",
          new String[] {"株式", "会社", "search", "サーバ", "動く", "いる"},
          new int[] {0, 0, 2, 8, 14, 17},
          new int[] {1, 1, 8, 13, 16, 19},
          new int[] {1, 1, 2, 1, 2, 2});
    }
  }

  /** Marks that NFKC makes half-width, which IPADIC does not have, are no terms; letters are. */
  public void testPunctuation() throws IOException {
    try (LinderaJapaneseAnalyzer analyzer = analyzer()) {
      assertAnalyzesTo(
          analyzer,
          "東京？「大阪」…～１２３％、Ａ＆Ｂ",
          new String[] {"東京", "大阪", "123", "a", "b"},
          new int[] {0, 4, 9, 14, 16},
          new int[] {2, 6, 12, 15, 17},
          new int[] {1, 2, 2, 2, 2});
      assertAnalyzesTo(analyzer, "（）！(!) ♪", new String[0]);
    }
  }

  /**
   * The names of the steps make an analyzer that gives the same terms, at the same positions, also
   * at the end. Only the offsets can differ, for a character that becomes several words.
   */
  public void testSameAsCustomAnalyzer() throws IOException {
    try (LinderaJapaneseAnalyzer analyzer = analyzer();
        CustomAnalyzer custom =
            CustomAnalyzer.builder()
                .addCharFilter("linderaUnicodeNormalize")
                .withTokenizer(
                    "lindera", "dictionary", LinderaTestDictionary.path(), "mode", "decompose")
                .addTokenFilter("linderaJapaneseBaseForm")
                .addTokenFilter("linderaJapaneseStopTags")
                .addTokenFilter("linderaPunctuation")
                .addTokenFilter("linderaJapaneseKatakanaStem")
                .addTokenFilter("lowercase")
                .build()) {
      List<String> texts =
          new ArrayList<>(
              List.of(
                  "「東京」（関西国際空港）で、コーヒーを飲んだ！？　Ｌｕｃｅｎｅ＋ﾎﾃﾙ…―～＝・終わり。（）",
                  "㍿のＳｅａｒｃｈｻｰﾊﾞｰが動いている",
                  "（）！(!) ♪",
                  ""));
      String[] parts = {"東京", "飲んだ", "（", "）", "！", "。", "は", "ｻｰﾊﾞｰ", "Ａ", "㌔", "😀", " ", "を"};
      for (int i = 0; i < 200 * RANDOM_MULTIPLIER; i++) {
        StringBuilder text = new StringBuilder(TestUtil.randomAnalysisString(random(), 20, false));
        for (int j = random().nextInt(10); j > 0; j--) {
          text.append(RandomPicks.randomFrom(random(), parts));
        }
        texts.add(text.toString());
      }
      for (String text : texts) {
        assertEquals(
            text,
            LinderaTestTokens.termsAndPositions(analyzer, text),
            LinderaTestTokens.termsAndPositions(custom, text));
        assertEquals(analyzer.normalize("field", text), custom.normalize("field", text));
      }
    }
  }

  /** What is removed at the end counts in the positions, for the next value of the field. */
  public void testRemovedAtEnd() throws IOException {
    try (LinderaJapaneseAnalyzer analyzer = analyzer();
        TokenStream stream = analyzer.tokenStream("field", "本を買いました。")) {
      assertTokenStreamContents(
          stream,
          new String[] {"本", "買う"},
          new int[] {0, 2},
          new int[] {1, 4},
          null,
          new int[] {1, 2},
          new int[] {1, 1},
          8,
          3,
          null,
          true,
          null);
    }
  }

  /** The configuration file that the environment names changes a builder, and not the analyzer. */
  public void testEnvironment() throws Exception {
    Path config = createTempFile("lindera", ".yml");
    Files.writeString(
        config,
        """
        character_filters:
          - kind: mapping
            args:
              mapping:
                東京: 大阪
        """);
    Path terms = createTempFile("terms", ".txt");
    ProcessBuilder java =
        new ProcessBuilder(
            Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "--enable-native-access=ALL-UNNAMED",
            "-cp",
            System.getProperty("java.class.path"),
            InEnvironment.class.getName(),
            LinderaTestDictionary.path().toString(),
            terms.toString());
    java.environment().put("LINDERA_CONFIG_FILE", config.toString());
    assertEquals(0, java.inheritIO().start().waitFor());
    assertEquals(List.of("builder: 大阪", "analyzer: 東京"), Files.readAllLines(terms));
  }

  /** Writes the terms of a text, in a process whose environment the test sets. */
  public static final class InEnvironment {
    private InEnvironment() {}

    /**
     * Runs in the process.
     *
     * @param args the dictionary, and the file to write
     */
    public static void main(String[] args) throws IOException {
      try (Dictionary dictionary = Dictionary.load(args[0]);
          TokenizerBuilder builder = new TokenizerBuilder().setDictionary(dictionary);
          dev.lindera.Tokenizer tokenizer = builder.build();
          LinderaJapaneseAnalyzer analyzer = new LinderaJapaneseAnalyzer(dictionary);
          TokenStream stream = analyzer.tokenStream("field", "東京")) {
        CharTermAttribute term = stream.addAttribute(CharTermAttribute.class);
        stream.reset();
        stream.incrementToken();
        Files.write(
            Path.of(args[1]),
            List.of("builder: " + tokenizer.tokenize("東京").get(0).surface(), "analyzer: " + term));
      }
    }
  }

  public void testMode() throws IOException {
    try (LinderaJapaneseAnalyzer analyzer =
        analyzer(
            Mode.NORMAL, LinderaJapaneseAnalyzer.getDefaultStopTags(), CharArraySet.EMPTY_SET)) {
      assertAnalyzesTo(analyzer, "関西国際空港に行く", new String[] {"関西国際空港", "行く"});
    }
  }

  public void testStopTags() throws IOException {
    try (LinderaJapaneseAnalyzer analyzer =
        analyzer(Mode.DECOMPOSE, Set.of("動詞,自立"), CharArraySet.EMPTY_SET)) {
      assertAnalyzesTo(
          analyzer, "空港に行く", new String[] {"空港", "に"}, new int[] {0, 2}, new int[] {2, 3});
    }
    try (LinderaJapaneseAnalyzer analyzer =
        analyzer(Mode.DECOMPOSE, Set.of(), CharArraySet.EMPTY_SET)) {
      assertAnalyzesTo(analyzer, "空港に行く", new String[] {"空港", "に", "行く"});
    }
    // A tag is a whole part of speech: this one is that of no particle here.
    try (LinderaJapaneseAnalyzer analyzer =
        analyzer(Mode.DECOMPOSE, Set.of("助詞"), CharArraySet.EMPTY_SET)) {
      assertAnalyzesTo(analyzer, "空港に行く", new String[] {"空港", "に", "行く"});
    }
  }

  /** The stop words are compared with the terms of the index. */
  public void testStopWords() throws IOException {
    CharArraySet stopWords = new CharArraySet(List.of("行く", "the", "サーバ"), false);
    try (LinderaJapaneseAnalyzer analyzer =
        analyzer(Mode.DECOMPOSE, LinderaJapaneseAnalyzer.getDefaultStopTags(), stopWords)) {
      assertAnalyzesTo(
          analyzer,
          "Ｔｈｅ空港とサーバーに行った空港",
          new String[] {"空港", "空港"},
          new int[] {3, 14},
          new int[] {5, 16},
          new int[] {2, 6});
    }
  }

  public void testUserDictionary() throws IOException {
    Path csv = createTempFile("userdic", ".csv");
    Files.writeString(csv, "トートバッグ限定,カスタム名詞,トートバッグゲンテイ\n", StandardCharsets.UTF_8);
    LinderaJapaneseAnalyzer analyzer;
    try (Dictionary dictionary = Dictionary.load(LinderaTestDictionary.path());
        UserDictionary userDictionary = UserDictionary.loadFor(csv.toString(), dictionary)) {
      analyzer =
          new LinderaJapaneseAnalyzer(
              dictionary,
              userDictionary,
              Mode.DECOMPOSE,
              LinderaJapaneseAnalyzer.getDefaultStopTags(),
              CharArraySet.EMPTY_SET);
    }
    try (analyzer) {
      assertAnalyzesTo(analyzer, "空港でトートバッグ限定", new String[] {"空港", "トートバッグ限定"});
    }
  }

  /** The default stop tags are those of the JapaneseAnalyzer of Lucene (stoptags.txt). */
  public void testDefaultStopTags() {
    assertEquals(27, LinderaJapaneseAnalyzer.getDefaultStopTags().size());
    expectThrows(
        UnsupportedOperationException.class,
        () -> LinderaJapaneseAnalyzer.getDefaultStopTags().clear());
  }

  /** A query term that is not tokenized gets the characters and the lower case of the index. */
  public void testNormalize() throws IOException {
    try (LinderaJapaneseAnalyzer analyzer = analyzer()) {
      assertEquals(new BytesRef("search"), analyzer.normalize("field", "Ｓｅａｒｃｈ"));
      assertEquals(new BytesRef("サーバ"), analyzer.normalize("field", "ｻｰﾊﾞ"));
      // A letter whose lower case is another one in Lindera (and in String.toLowerCase).
      assertEquals(new BytesRef("i"), analyzer.normalize("field", "İ"));
      assertAnalyzesTo(analyzer, "İ", new String[] {"i"});
    }
  }

  /** Closing the analyzer frees its Lindera tokenizer, which a stream then cannot use. */
  public void testClose() {
    LinderaJapaneseAnalyzer analyzer = analyzer();
    TokenStream stream = analyzer.tokenStream("field", "東京");
    analyzer.close();
    analyzer.close();
    IllegalStateException e = expectThrows(IllegalStateException.class, stream::reset);
    assertTrue(e.getMessage(), e.getMessage().contains("closed"));
  }

  public void testClosedDictionary() {
    Dictionary dictionary = Dictionary.load(LinderaTestDictionary.path());
    dictionary.close();
    expectThrows(IllegalStateException.class, () -> new LinderaJapaneseAnalyzer(dictionary));
  }

  public void testRandomStrings() throws IOException {
    try (LinderaJapaneseAnalyzer analyzer = analyzer()) {
      checkRandomData(random(), analyzer, 200 * RANDOM_MULTIPLIER);
      checkRandomData(random(), analyzer, 3 * RANDOM_MULTIPLIER, 8192);
    }
  }
}
