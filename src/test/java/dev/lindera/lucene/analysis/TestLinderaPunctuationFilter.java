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

import java.io.IOException;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenFilterFactory;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.core.KeywordTokenizer;
import org.apache.lucene.analysis.core.WhitespaceTokenizer;
import org.apache.lucene.tests.analysis.BaseTokenStreamFactoryTestCase;

public class TestLinderaPunctuationFilter extends BaseTokenStreamFactoryTestCase {
  private static Analyzer analyzer() {
    return new Analyzer() {
      @Override
      protected TokenStreamComponents createComponents(String fieldName) {
        Tokenizer source = new WhitespaceTokenizer(newAttributeFactory());
        return new TokenStreamComponents(source, new LinderaPunctuationFilter(source));
      }
    };
  }

  /** A term with a letter or a digit is kept with its marks; the others leave a gap. */
  public void testRemoves() throws IOException {
    try (Analyzer analyzer = analyzer()) {
      assertAnalyzesTo(
          analyzer,
          "( 東京 、。 c++ ・ #1 ー 😀 $",
          new String[] {"東京", "c++", "#1", "ー", "😀"},
          new int[] {2, 8, 14, 17, 19},
          new int[] {4, 11, 16, 18, 21},
          new int[] {2, 2, 2, 1, 1});
    }
  }

  /** What is removed at the end counts in the positions, for the next value of the field. */
  public void testRemovedAtEnd() throws IOException {
    try (Analyzer analyzer = analyzer();
        TokenStream stream = analyzer.tokenStream("field", "東京 。 ！")) {
      assertTokenStreamContents(
          stream,
          new String[] {"東京"},
          new int[] {0},
          new int[] {2},
          null,
          new int[] {1},
          null,
          6,
          2,
          null,
          true,
          null);
    }
  }

  /** The general categories that the JapaneseTokenizer of Lucene discards, and no other. */
  public void testCategories() throws IOException {
    StringBuilder wrong = new StringBuilder();
    try (Analyzer analyzer =
        new Analyzer() {
          @Override
          protected TokenStreamComponents createComponents(String fieldName) {
            Tokenizer source = new KeywordTokenizer(newAttributeFactory(), 8);
            return new TokenStreamComponents(source, new LinderaPunctuationFilter(source));
          }
        }) {
      String marks = " \u2028\u2029\t\u200b-(（)）_、。…%+＋$￥^゛°〒“”";
      String others = "aAǅʰー々〆ゝあアｱ漢한1１Ⅳ²\u0301\u0903\u20dd\ue000";
      for (String text : (marks + others).split("")) {
        int terms = LinderaTestTokens.count(analyzer, text);
        if (terms != (marks.contains(text) ? 0 : 1)) {
          wrong.append(String.format(java.util.Locale.ROOT, "U+%04X ", (int) text.charAt(0)));
        }
      }
    }
    assertEquals("", wrong.toString());
  }

  public void testFactory() throws Exception {
    assertEquals(
        LinderaPunctuationFilterFactory.class,
        TokenFilterFactory.lookupClass("linderaPunctuation"));
    assertTokenStreamContents(
        tokenFilterFactory("linderaPunctuation").create(whitespaceMockTokenizer("東京 。 都")),
        new String[] {"東京", "都"},
        new int[] {1, 2});
    IllegalArgumentException e =
        expectThrows(
            IllegalArgumentException.class,
            () -> tokenFilterFactory("linderaPunctuation", "bogusArg", "x"));
    assertTrue(e.getMessage(), e.getMessage().contains("Unknown parameters"));
    expectThrows(UnsupportedOperationException.class, () -> new LinderaPunctuationFilterFactory());
  }

  public void testRandomStrings() throws IOException {
    try (Analyzer analyzer = analyzer()) {
      checkRandomData(random(), analyzer, 200 * RANDOM_MULTIPLIER);
    }
  }
}
