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
import dev.lindera.TokenizerBuilder;
import dev.lindera.TokenizerOptions;
import dev.lindera.UserDictionary;
import dev.lindera.lucene.analysis.tokenattributes.LinderaTokenAttribute;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.StopFilter;
import org.apache.lucene.analysis.TokenFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.core.WhitespaceTokenizer;
import org.apache.lucene.analysis.synonym.SynonymGraphFilter;
import org.apache.lucene.analysis.synonym.SynonymMap;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionIncrementAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionLengthAttribute;
import org.apache.lucene.tests.analysis.BaseTokenStreamTestCase;
import org.apache.lucene.util.CharsRef;
import org.apache.lucene.util.CharsRefBuilder;
import org.junit.AfterClass;
import org.junit.BeforeClass;

public class TestLinderaTokenFilter extends BaseTokenStreamTestCase {
  /** A filter, its arguments, and a text it changes. */
  private record Case(String kind, String args, String text) {}

  private static final List<Case> JAPANESE =
      List.of(
          new Case("japanese_base_form", "{}", "本を読んだ"),
          new Case(
              "japanese_compound_word",
              "{\"tags\": [\"名詞,数\", \"名詞,接尾,助数詞\"], \"new_tag\": \"名詞,数\"}",
              "10月18日に行く"),
          new Case("japanese_kana", "{\"kind\": \"hiragana\"}", "𠮷野家のコーヒー"),
          new Case("japanese_katakana_stem", "{\"min\": 3}", "コンピューターを買う"),
          new Case("japanese_keep_tags", "{\"tags\": [\"名詞,一般\"]}", "彼は本を読んだ。"),
          new Case("japanese_number", "{\"tags\": [\"名詞,数\"]}", "一二三円と十五円"),
          new Case("japanese_reading_form", "{}", "本を読むxyzzy"),
          new Case("japanese_stop_tags", "{\"tags\": [\"助詞,格助詞,一般\", \"記号,句点\"]}", "彼は本を読んだ。"),
          new Case("keep_words", "{\"words\": [\"本\", \"彼\"]}", "彼は本を読んだ。"),
          new Case("length", "{\"min\": 2, \"max\": 3}", "彼はコーヒーを飲んだ。"),
          new Case("lowercase", "{}", "Linderaの辞書"),
          new Case("mapping", "{\"mapping\": {\"籠\": \"篭\", \"本\": \"書籍\"}}", "籠原駅で本を読む"),
          new Case("remove_diacritical_mark", "{\"japanese\": true}", "Caféでガムを買う"),
          new Case("stop_words", "{\"words\": [\"は\", \"を\"]}", "彼は本を読んだ。"),
          new Case("uppercase", "{}", "Linderaの辞書"));

  private static final List<Case> KOREAN =
      List.of(
          new Case(
              "korean_compound_word",
              "{\"tags\": [\"NNG\", \"NNP\"], \"new_tag\": \"CP\"}",
              "하네다공항한정토트백"),
          new Case("korean_decompound", "{\"mode\": \"discard\"}", "𠮷 하네다공항한정토트백"),
          new Case("korean_decompound", "{\"mode\": \"mixed\"}", "서울특별시에서 일한다"),
          new Case("korean_keep_tags", "{\"tags\": [\"NNG\"]}", "한국어의형태소해석을실시할수있습니다."),
          new Case("korean_number", "{}", "백이십삼원"),
          new Case("korean_reading_form", "{}", "大韓民國 만세"),
          new Case("korean_stop_tags", "{\"tags\": [\"JKG\", \"JKO\"]}", "한국어의형태소해석을실시할수있습니다."));

  private static Dictionary ipadic;
  private static Dictionary koDic;
  private static dev.lindera.Tokenizer japanese;
  private static dev.lindera.Tokenizer korean;

  @BeforeClass
  public static void beforeClass() {
    ipadic = Dictionary.load(LinderaTestDictionary.path());
    koDic = Dictionary.load(LinderaTestDictionary.koDicPath());
    japanese = dev.lindera.Tokenizer.create(ipadic);
    korean = dev.lindera.Tokenizer.create(koDic);
  }

  @AfterClass
  public static void afterClass() {
    japanese.close();
    korean.close();
    ipadic.close();
    koDic.close();
    japanese = null;
    korean = null;
    ipadic = null;
    koDic = null;
  }

  /** An analyzer of a tokenizer that has its dictionary, and token filters. */
  private static Analyzer analyzer(
      dev.lindera.Tokenizer lindera, Dictionary dictionary, UnaryOperator<TokenStream> filters) {
    return new Analyzer() {
      @Override
      protected TokenStreamComponents createComponents(String fieldName) {
        Tokenizer source = new LinderaTokenizer(newAttributeFactory(), lindera, dictionary);
        return new TokenStreamComponents(source, filters.apply(source));
      }
    };
  }

  private static dev.lindera.TokenFilter filter(Case c) {
    return dev.lindera.TokenFilter.create(c.kind, c.args);
  }

  /**
   * Each filter after the tokenizer gives what a Lindera tokenizer with the filter in its pipeline
   * gives. The two filters of the dependencies are in {@link #testDependencies}.
   */
  public void testSameAsInThePipeline() throws IOException {
    for (List<Case> cases : List.of(JAPANESE, KOREAN)) {
      dev.lindera.Tokenizer plain = cases == JAPANESE ? japanese : korean;
      Dictionary dictionary = cases == JAPANESE ? ipadic : koDic;
      for (Case c : cases) {
        try (dev.lindera.TokenFilter filter = filter(c);
            TokenizerBuilder builder =
                new TokenizerBuilder().setDictionary(dictionary).appendTokenFilter(filter);
            dev.lindera.Tokenizer pipeline = builder.build();
            Analyzer unfiltered = analyzer(plain, dictionary, s -> s);
            Analyzer after = analyzer(plain, dictionary, s -> new LinderaTokenFilter(s, filter));
            Analyzer inside = analyzer(pipeline, dictionary, s -> s)) {
          List<String> actual = LinderaTestTokens.lines(after, c.text);
          assertEquals(c.toString(), LinderaTestTokens.lines(inside, c.text), actual);
          assertNotEquals(
              c + " changes nothing", LinderaTestTokens.lines(unfiltered, c.text), actual);
        }
      }
    }
  }

  /**
   * The dependencies that one filter finds reach the next one, which makes pairs of them, as they
   * do in the pipeline of a Lindera tokenizer.
   */
  public void testDependencies() throws IOException {
    String text = "頭痛を治す薬を飲んだ。";
    try (dev.lindera.TokenFilter dependency =
            dev.lindera.TokenFilter.create(
                "japanese_dependency", Map.of("model", LinderaTestDictionary.dependencyModel()));
        dev.lindera.TokenFilter pair = dev.lindera.TokenFilter.create("japanese_dependency_pair");
        TokenizerBuilder builder =
            new TokenizerBuilder().setDictionary(ipadic).appendTokenFilter(dependency);
        dev.lindera.Tokenizer dependencies = builder.build();
        dev.lindera.Tokenizer pairs = builder.appendTokenFilter(pair).build();
        Analyzer insideDependencies = analyzer(dependencies, ipadic, s -> s);
        Analyzer insidePairs = analyzer(pairs, ipadic, s -> s);
        Analyzer afterDependency =
            analyzer(japanese, ipadic, s -> new LinderaTokenFilter(s, dependency));
        Analyzer afterPair =
            analyzer(
                japanese,
                ipadic,
                s -> new LinderaTokenFilter(new LinderaTokenFilter(s, dependency), pair))) {
      List<String> actual = LinderaTestTokens.lines(afterDependency, text);
      assertEquals(LinderaTestTokens.lines(insideDependencies, text), actual);
      assertFalse(actual.toString(), actual.get(0).endsWith("Optional.empty"));
      assertEquals(
          LinderaTestTokens.lines(insidePairs, text), LinderaTestTokens.lines(afterPair, text));
      assertAnalyzesTo(
          afterPair,
          text,
          new String[] {"頭痛>治す", "治す>薬", "薬>飲む"},
          new int[] {0, 3, 5},
          new int[] {5, 7, 11},
          new int[] {1, 1, 1});
    }
  }

  /** Several filters in a row, where each one works on what the one before it made. */
  public void testSeveralFilters() throws IOException {
    List<Case> cases =
        List.of(
            new Case("japanese_stop_tags", "{\"tags\": [\"助詞,連体化\"]}", ""),
            new Case(
                "japanese_compound_word",
                "{\"tags\": [\"名詞,数\", \"名詞,一般\"], \"new_tag\": \"名詞,一般\"}",
                ""),
            new Case("japanese_katakana_stem", "{\"min\": 3}", ""));
    List<dev.lindera.TokenFilter> filters =
        cases.stream().map(TestLinderaTokenFilter::filter).toList();
    try (TokenizerBuilder builder = new TokenizerBuilder().setDictionary(ipadic)) {
      filters.forEach(builder::appendTokenFilter);
      try (dev.lindera.Tokenizer pipeline = builder.build();
          Analyzer inside = analyzer(pipeline, ipadic, s -> s);
          Analyzer after =
              analyzer(
                  japanese,
                  ipadic,
                  s -> {
                    for (dev.lindera.TokenFilter filter : filters) {
                      s = new LinderaTokenFilter(s, filter);
                    }
                    return s;
                  })) {
        String text = "本の猫と10 20のコンピューター";
        assertEquals(LinderaTestTokens.lines(inside, text), LinderaTestTokens.lines(after, text));
      }
    } finally {
      filters.forEach(dev.lindera.TokenFilter::close);
    }
  }

  /** A token that a filter removed leaves a gap, also at the end of the text. */
  public void testRemovedTokens() throws IOException {
    try (dev.lindera.TokenFilter filter =
            dev.lindera.TokenFilter.create(
                "japanese_stop_tags", "{\"tags\": [\"助詞,格助詞,一般\", \"名詞,一般\", \"記号,句点\"]}");
        Analyzer analyzer = analyzer(japanese, ipadic, s -> new LinderaTokenFilter(s, filter))) {
      try (TokenStream stream = analyzer.tokenStream("field", "東京都に住む本。")) {
        assertTokenStreamContents(
            stream,
            new String[] {"東京", "都", "住む"},
            new int[] {0, 2, 4},
            new int[] {2, 3, 6},
            null,
            new int[] {1, 1, 2},
            new int[] {1, 1, 1},
            8,
            2,
            null,
            true,
            null);
      }
      // All of them.
      try (TokenStream stream = analyzer.tokenStream("field", "本。")) {
        assertTokenStreamContents(
            stream,
            new String[0],
            new int[0],
            new int[0],
            null,
            new int[0],
            new int[0],
            2,
            2,
            null,
            true,
            null);
      }
    }
  }

  /** The terms of a stream with their positions, and the positions after the last one. */
  private static List<String> positions(Analyzer analyzer, String text) throws IOException {
    List<String> lines = new ArrayList<>();
    try (TokenStream stream = analyzer.tokenStream("field", text)) {
      CharTermAttribute term = stream.getAttribute(CharTermAttribute.class);
      PositionIncrementAttribute increment = stream.getAttribute(PositionIncrementAttribute.class);
      PositionLengthAttribute length = stream.getAttribute(PositionLengthAttribute.class);
      stream.reset();
      while (stream.incrementToken()) {
        lines.add(
            term + " +" + increment.getPositionIncrement() + " x" + length.getPositionLength());
      }
      stream.end();
      lines.add("end +" + increment.getPositionIncrement());
    }
    return lines;
  }

  /**
   * A filter that removes tokens leaves the gaps that the one of Lucene leaves, also at the end,
   * and also where a token that it keeps spans the ones that it removes.
   */
  public void testSameGapsAsStopFilter() throws IOException {
    record Stop(Case before, List<String> words, String end) {}
    Case parts = new Case("korean_decompound", "{\"mode\": \"mixed\"}", "서울특별시에서");
    Case joined = new Case(JAPANESE.get(1).kind, JAPANESE.get(1).args, "10月18日。");
    for (Stop stop :
        List.of(
            new Stop(parts, List.of("에서"), "end +1"),
            new Stop(parts, List.of("시", "에서"), "end +2"),
            new Stop(parts, List.of("서울", "특별", "시", "에서"), "end +3"),
            new Stop(parts, List.of("서울특별시", "서울", "특별", "시", "에서"), "end +4"),
            new Stop(parts, List.of("서울특별시", "특별"), "end +0"),
            new Stop(joined, List.of("。"), "end +2"),
            new Stop(joined, List.of("18日", "。"), "end +3"))) {
      boolean isKorean = stop.before == parts;
      dev.lindera.Tokenizer lindera = isKorean ? korean : japanese;
      Dictionary dictionary = isKorean ? koDic : ipadic;
      CharArraySet words = new CharArraySet(stop.words, false);
      try (dev.lindera.TokenFilter before = filter(stop.before);
          dev.lindera.TokenFilter filter =
              dev.lindera.TokenFilter.create("stop_words", Map.of("words", stop.words));
          Analyzer lucene =
              analyzer(
                  lindera,
                  dictionary,
                  s -> new StopFilter(new LinderaTokenFilter(s, before), words));
          Analyzer actual =
              analyzer(
                  lindera,
                  dictionary,
                  s -> new LinderaTokenFilter(new LinderaTokenFilter(s, before), filter))) {
        List<String> expected = positions(lucene, stop.before.text);
        assertEquals(stop.toString(), stop.end, expected.get(expected.size() - 1));
        assertEquals(stop.toString(), expected, positions(actual, stop.before.text));
      }
    }
  }

  /** Tokens merged at the end leave no gap there: the merged one spans their positions. */
  public void testMergedAtEnd() throws IOException {
    Case c = JAPANESE.get(1);
    try (dev.lindera.TokenFilter filter = filter(c);
        Analyzer analyzer = analyzer(japanese, ipadic, s -> new LinderaTokenFilter(s, filter));
        TokenStream stream = analyzer.tokenStream("field", "10月18日")) {
      assertTokenStreamContents(
          stream,
          new String[] {"10", "月", "18日"},
          new int[] {0, 2, 3},
          new int[] {2, 3, 6},
          null,
          new int[] {1, 1, 1},
          new int[] {1, 1, 2},
          6,
          0,
          null,
          true,
          null);
    }
  }

  /** A split word over its parts: several tokens at one position. */
  public void testGraph() throws IOException {
    try (dev.lindera.TokenFilter filter =
            dev.lindera.TokenFilter.create("korean_decompound", "{\"mode\": \"mixed\"}");
        Analyzer analyzer = analyzer(korean, koDic, s -> new LinderaTokenFilter(s, filter))) {
      assertAnalyzesTo(
          analyzer,
          "서울특별시에서",
          new String[] {"서울특별시", "서울", "특별", "시", "에서"},
          new int[] {0, 0, 2, 4, 5},
          new int[] {5, 2, 4, 5, 7},
          null,
          new int[] {1, 0, 1, 1, 1},
          new int[] {3, 1, 1, 1, 1});
    }
  }

  /** The filter works on the terms that a filter of Lucene before it wrote. */
  public void testAfterLuceneFilter() throws IOException {
    try (dev.lindera.TokenFilter filter =
            dev.lindera.TokenFilter.create("stop_words", "{\"words\": [\"lindera\"]}");
        Analyzer analyzer =
            analyzer(
                japanese, ipadic, s -> new LinderaTokenFilter(new LowerCaseFilter(s), filter))) {
      assertAnalyzesTo(
          analyzer,
          "LinderaとLucene",
          new String[] {"と", "lucene"},
          new int[] {7, 8},
          new int[] {8, 14},
          new int[] {2, 1});
    }
  }

  /**
   * Tokens that a synonym filter added, with no Lindera token, are unknown words. The others keep
   * their details at the positions it moved them to: the particle is still removed.
   */
  public void testAfterSynonyms() throws IOException {
    SynonymMap.Builder builder = new SynonymMap.Builder();
    CharsRef synonym = SynonymMap.Builder.join(new String[] {"関西", "エアポート"}, new CharsRefBuilder());
    builder.add(new CharsRef("関西国際空港"), synonym, true);
    SynonymMap synonyms = builder.build();
    try (dev.lindera.TokenFilter filter =
            dev.lindera.TokenFilter.create("japanese_stop_tags", "{\"tags\": [\"助詞,格助詞,一般\"]}");
        Analyzer analyzer =
            analyzer(
                japanese,
                ipadic,
                s -> new LinderaTokenFilter(new SynonymGraphFilter(s, synonyms, false), filter))) {
      assertAnalyzesTo(
          analyzer,
          "関西国際空港に行く",
          new String[] {"関西", "関西国際空港", "エアポート", "行く"},
          new int[] {0, 0, 0, 7},
          new int[] {6, 6, 6, 9},
          null,
          new int[] {1, 0, 1, 2},
          new int[] {1, 2, 1, 1});
      assertEquals(
          "関西 0-6 +1 x1 [] 0 true Optional.empty",
          LinderaTestTokens.lines(analyzer, "関西国際空港に行く").get(0));
    }
  }

  /** A filter that cuts the terms after one char, even between two surrogates. */
  private static final class CutFilter extends TokenFilter {
    private final CharTermAttribute term = addAttribute(CharTermAttribute.class);

    CutFilter(TokenStream input) {
      super(input);
    }

    @Override
    public boolean incrementToken() throws IOException {
      if (!input.incrementToken()) {
        return false;
      }
      term.setLength(1);
      return true;
    }
  }

  /** A lone surrogate that a filter before left becomes the replacement character. */
  public void testLoneSurrogates() throws IOException {
    try (dev.lindera.TokenFilter filter = dev.lindera.TokenFilter.create("lowercase");
        Analyzer analyzer =
            analyzer(japanese, ipadic, s -> new LinderaTokenFilter(new CutFilter(s), filter))) {
      assertAnalyzesTo(analyzer, "𠮷", new String[] {String.valueOf((char) 0xFFFD)});
    }
  }

  /** The words of a user dictionary keep their details, which the dictionary does not have. */
  public void testUserDictionary() throws IOException {
    Path csv = createTempFile("userdic", ".csv");
    Files.writeString(csv, "トートバッグ限定,カスタム名詞,トートバッグゲンテイ\n", StandardCharsets.UTF_8);
    try (UserDictionary userDictionary = UserDictionary.loadFor(csv.toString(), ipadic);
        dev.lindera.Tokenizer lindera =
            dev.lindera.Tokenizer.create(
                ipadic, TokenizerOptions.builder().userDictionary(userDictionary).build());
        dev.lindera.TokenFilter filter =
            dev.lindera.TokenFilter.create("japanese_keep_tags", "{\"tags\": [\"カスタム名詞\"]}");
        dev.lindera.TokenFilter reading = dev.lindera.TokenFilter.create("japanese_reading_form");
        Analyzer analyzer =
            analyzer(
                lindera,
                ipadic,
                s -> new LinderaTokenFilter(new LinderaTokenFilter(s, filter), reading))) {
      assertAnalyzesTo(
          analyzer,
          "関西国際空港トートバッグ限定",
          new String[] {"トートバッグゲンテイ"},
          new int[] {6},
          new int[] {14},
          new int[] {2});
    }
  }

  /** The dictionary comes with the tokens; without it, the message says what is missing. */
  public void testNoDictionary() throws IOException {
    try (dev.lindera.TokenFilter filter = dev.lindera.TokenFilter.create("lowercase")) {
      for (Tokenizer tokenizer :
          List.of(new LinderaTokenizer(japanese), new WhitespaceTokenizer())) {
        tokenizer.setReader(new StringReader("東京"));
        try (TokenStream stream = new LinderaTokenFilter(tokenizer, filter)) {
          stream.reset();
          IllegalStateException e =
              expectThrows(IllegalStateException.class, stream::incrementToken);
          assertTrue(e.getMessage(), e.getMessage().contains("LinderaTokenizer"));
        }
      }
    }
  }

  /** The filter hands the dictionary on, and clears it after the last token. */
  public void testDictionaryOfTheAttribute() throws IOException {
    try (dev.lindera.TokenFilter filter = dev.lindera.TokenFilter.create("lowercase");
        Analyzer analyzer = analyzer(japanese, ipadic, s -> new LinderaTokenFilter(s, filter));
        TokenStream stream = analyzer.tokenStream("field", "東京")) {
      LinderaTokenAttribute lindera = stream.getAttribute(LinderaTokenAttribute.class);
      stream.reset();
      assertTrue(stream.incrementToken());
      assertSame(ipadic, lindera.getDictionary());
      assertFalse(stream.incrementToken());
      stream.end();
      assertNull(lindera.getDictionary());
    }
  }

  public void testRandomStrings() throws IOException {
    for (Case c : List.of(JAPANESE.get(0), JAPANESE.get(1), JAPANESE.get(7), KOREAN.get(2))) {
      boolean isKorean = c.kind.startsWith("korean");
      try (dev.lindera.TokenFilter filter = filter(c);
          dev.lindera.Tokenizer decompose =
              dev.lindera.Tokenizer.create(
                  ipadic, TokenizerOptions.builder().mode(Mode.DECOMPOSE).build());
          Analyzer analyzer =
              analyzer(
                  isKorean ? korean : decompose,
                  isKorean ? koDic : ipadic,
                  s -> new LinderaTokenFilter(s, filter))) {
        checkRandomData(random(), analyzer, 50 * RANDOM_MULTIPLIER);
        checkRandomData(random(), analyzer, RANDOM_MULTIPLIER, 8192);
      }
    }
  }
}
