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
import dev.lindera.lucene.analysis.tokenattributes.LinderaTokenAttribute;
import java.io.IOException;
import java.io.Reader;
import java.util.List;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.charfilter.MappingCharFilter;
import org.apache.lucene.analysis.charfilter.NormalizeCharMap;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.tests.analysis.BaseTokenStreamTestCase;
import org.junit.AfterClass;
import org.junit.BeforeClass;

public class TestLinderaTokenizer extends BaseTokenStreamTestCase {
  private static dev.lindera.Tokenizer normal;
  private static dev.lindera.Tokenizer decompose;

  @BeforeClass
  public static void beforeClass() {
    try (Dictionary dictionary = Dictionary.load(LinderaTestDictionary.path())) {
      normal = dev.lindera.Tokenizer.create(dictionary);
      decompose =
          dev.lindera.Tokenizer.create(
              dictionary, TokenizerOptions.builder().mode(Mode.DECOMPOSE).build());
    }
  }

  @AfterClass
  public static void afterClass() {
    normal.close();
    decompose.close();
    normal = null;
    decompose = null;
  }

  /** An analyzer of a tokenizer alone, which runs the Lindera tokenizer. */
  private static Analyzer analyzer(dev.lindera.Tokenizer lindera) {
    return new Analyzer() {
      @Override
      protected TokenStreamComponents createComponents(String fieldName) {
        return new TokenStreamComponents(new LinderaTokenizer(newAttributeFactory(), lindera));
      }
    };
  }

  public void testSegments() throws IOException {
    try (Analyzer analyzer = analyzer(normal)) {
      assertAnalyzesTo(
          analyzer,
          "関西国際空港限定トートバッグ",
          new String[] {"関西国際空港", "限定", "トートバッグ"},
          new int[] {0, 6, 8},
          new int[] {6, 8, 14},
          new int[] {1, 1, 1});
      assertAnalyzesTo(
          analyzer,
          "東京都に住む",
          new String[] {"東京", "都", "に", "住む"},
          new int[] {0, 2, 3, 4},
          new int[] {2, 3, 4, 6},
          new int[] {1, 1, 1, 1});
    }
  }

  public void testDecompose() throws IOException {
    try (Analyzer analyzer = analyzer(decompose)) {
      assertAnalyzesTo(
          analyzer,
          "関西国際空港限定トートバッグ",
          new String[] {"関西", "国際", "空港", "限定", "トートバッグ"},
          new int[] {0, 2, 4, 6, 8},
          new int[] {2, 4, 6, 8, 14},
          new int[] {1, 1, 1, 1, 1});
    }
  }

  /** Whitespace separates tokens and is no token itself; the offsets skip it. */
  public void testWhitespace() throws IOException {
    try (Analyzer analyzer = analyzer(normal)) {
      assertAnalyzesTo(
          analyzer, "東京 大阪", new String[] {"東京", "大阪"}, new int[] {0, 3}, new int[] {2, 5});
      assertAnalyzesTo(analyzer, "   ", new String[0]);
      assertAnalyzesTo(analyzer, "", new String[0]);
    }
  }

  /** The offsets are indexes of the Java string: a character beyond the BMP counts 2. */
  public void testSurrogatePairs() throws IOException {
    try (Analyzer analyzer = analyzer(normal)) {
      assertAnalyzesTo(
          analyzer,
          "𠮷野家で食べた",
          new String[] {"𠮷", "野家", "で", "食べ", "た"},
          new int[] {0, 2, 4, 5, 7},
          new int[] {2, 4, 5, 7, 8});
    }
  }

  /**
   * A lone surrogate, which has no UTF-8 and which lindera-java refuses, is tokenized as the
   * replacement character, and the offsets of the other tokens stay those of the text.
   */
  public void testLoneSurrogates() throws IOException {
    char high = (char) 0xD800;
    char low = (char) 0xDC00;
    String replacement = String.valueOf((char) 0xFFFD);
    try (Analyzer analyzer = analyzer(normal)) {
      assertAnalyzesTo(
          analyzer,
          "東京" + high + "都",
          new String[] {"東京", replacement, "都"},
          new int[] {0, 2, 3},
          new int[] {2, 3, 4});
      assertAnalyzesTo(
          analyzer,
          low + "東京" + high,
          new String[] {replacement, "東京", replacement},
          new int[] {0, 1, 3},
          new int[] {1, 3, 4});
      // A low surrogate before a high one is no pair: both are replaced.
      assertAnalyzesTo(
          analyzer,
          "東京" + low + high,
          new String[] {"東京", replacement + replacement},
          new int[] {0, 2},
          new int[] {2, 4});
    }
  }

  /** The offsets after a character filter that changes the length point into the original text. */
  public void testOffsetsAfterCharFilter() throws IOException {
    NormalizeCharMap.Builder map = new NormalizeCharMap.Builder();
    map.add("関空", "関西国際空港");
    NormalizeCharMap normalizeCharMap = map.build();
    Analyzer analyzer =
        new Analyzer() {
          @Override
          protected TokenStreamComponents createComponents(String fieldName) {
            return new TokenStreamComponents(new LinderaTokenizer(newAttributeFactory(), normal));
          }

          @Override
          protected Reader initReader(String fieldName, Reader reader) {
            return new MappingCharFilter(normalizeCharMap, reader);
          }
        };
    try (analyzer) {
      assertAnalyzesTo(
          analyzer, "関空限定", new String[] {"関西国際空港", "限定"}, new int[] {0, 2}, new int[] {2, 4});
    }
  }

  /**
   * The positions that the token filters of a Lindera tokenizer give become the position increments
   * and lengths: a gap where japanese_stop_tags removed a particle, and two positions for the
   * number and its counter that japanese_compound_word merged.
   */
  public void testPositionsOfTokenFilters() throws IOException {
    try (TokenizerBuilder builder =
            new TokenizerBuilder()
                .setDictionary(LinderaTestDictionary.path())
                .appendTokenFilter("japanese_stop_tags", "{\"tags\": [\"助詞,格助詞,一般\"]}");
        dev.lindera.Tokenizer stopTags = builder.build();
        Analyzer analyzer = analyzer(stopTags)) {
      assertAnalyzesTo(
          analyzer,
          "東京都に住む",
          new String[] {"東京", "都", "住む"},
          new int[] {0, 2, 4},
          new int[] {2, 3, 6},
          null,
          new int[] {1, 1, 2},
          new int[] {1, 1, 1});
    }
    try (TokenizerBuilder builder =
            new TokenizerBuilder()
                .setDictionary(LinderaTestDictionary.path())
                .appendTokenFilter(
                    "japanese_compound_word",
                    "{\"tags\": [\"名詞,数\", \"名詞,接尾,助数詞\"], \"new_tag\": \"名詞,数\"}");
        dev.lindera.Tokenizer compound = builder.build();
        Analyzer analyzer = analyzer(compound)) {
      assertAnalyzesTo(
          analyzer,
          "10月18日に行く",
          new String[] {"10", "月", "18日", "に", "行く"},
          new int[] {0, 2, 3, 6, 7},
          new int[] {2, 3, 6, 7, 9},
          null,
          new int[] {1, 1, 1, 2, 1},
          new int[] {1, 1, 2, 1, 1});
    }
  }

  /** The attribute holds the Lindera token: its details, word ID and whether it is unknown. */
  public void testLinderaTokenAttribute() throws IOException {
    try (Analyzer analyzer = analyzer(normal);
        TokenStream stream = analyzer.tokenStream("field", "関西国際空港限定トートバッグ")) {
      CharTermAttribute term = stream.getAttribute(CharTermAttribute.class);
      LinderaTokenAttribute lindera = stream.getAttribute(LinderaTokenAttribute.class);
      stream.reset();

      assertTrue(stream.incrementToken());
      assertEquals("関西国際空港", term.toString());
      assertEquals(
          List.of("名詞", "固有名詞", "組織", "*", "*", "*", "関西国際空港", "カンサイコクサイクウコウ", "カンサイコクサイクーコー"),
          lindera.getDetails());
      assertFalse(lindera.isUnknown());
      assertEquals(lindera.getToken().wordId(), lindera.getWordId());
      assertTrue(lindera.getWordId() >= 0);

      assertTrue(stream.incrementToken());
      assertEquals("限定", term.toString());

      assertTrue(stream.incrementToken());
      assertEquals("トートバッグ", term.toString());
      assertTrue(lindera.isUnknown());
      assertEquals("名詞", lindera.getDetails().get(0));

      assertFalse(stream.incrementToken());
      stream.end();
      assertNull(lindera.getToken());
      assertNull(lindera.getDetails());
      assertEquals(-1, lindera.getWordId());
      assertFalse(lindera.isUnknown());
    }
  }

  /** A Lindera tokenizer that is closed fails the reset, with the exception of lindera-java. */
  public void testClosedLinderaTokenizer() throws IOException {
    dev.lindera.Tokenizer closed;
    try (Dictionary dictionary = Dictionary.load(LinderaTestDictionary.path())) {
      closed = dev.lindera.Tokenizer.create(dictionary);
    }
    closed.close();
    try (Tokenizer tokenizer = new LinderaTokenizer(closed)) {
      tokenizer.setReader(new java.io.StringReader("東京"));
      expectThrows(IllegalStateException.class, tokenizer::reset);
    }
  }

  public void testRandomStrings() throws IOException {
    try (Analyzer analyzer = analyzer(normal)) {
      checkRandomData(random(), analyzer, 200 * RANDOM_MULTIPLIER);
    }
  }

  public void testRandomHugeStrings() throws IOException {
    try (Analyzer analyzer = analyzer(normal)) {
      checkRandomData(random(), analyzer, 3 * RANDOM_MULTIPLIER, 8192);
    }
  }

  public void testRandomStringsDecompose() throws IOException {
    try (Analyzer analyzer = analyzer(decompose)) {
      checkRandomData(random(), analyzer, 100 * RANDOM_MULTIPLIER);
    }
  }
}
