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
import java.io.StringReader;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenFilterFactory;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.tests.analysis.BaseTokenStreamFactoryTestCase;

public class TestLinderaTokenFilterFactory extends BaseTokenStreamFactoryTestCase {
  private static final String PARTICLES = "{\"tags\": [\"助詞,格助詞,一般\"]}";

  public void testSpiName() {
    assertEquals(LinderaTokenFilterFactory.class, TokenFilterFactory.lookupClass("lindera"));
    assertTrue(TokenFilterFactory.availableTokenFilters().contains("lindera"));
  }

  public void testCreate() throws Exception {
    Tokenizer tokenizer =
        tokenizerFactory("lindera", "dictionary", LinderaTestDictionary.path())
            .create(newAttributeFactory());
    tokenizer.setReader(new StringReader("東京都に住んだ"));
    TokenStream stream =
        tokenFilterFactory("lindera", "kind", "japanese_stop_tags", "args", PARTICLES)
            .create(tokenizer);
    stream = tokenFilterFactory("lindera", "kind", "japanese_base_form").create(stream);
    assertTokenStreamContents(
        stream,
        new String[] {"東京", "都", "住む", "だ"},
        new int[] {0, 2, 4, 6},
        new int[] {2, 3, 6, 7},
        new int[] {1, 1, 2, 1});
  }

  public void testCustomAnalyzer() throws IOException {
    try (Analyzer analyzer =
        CustomAnalyzer.builder()
            .withTokenizer("lindera", "dictionary", LinderaTestDictionary.path())
            .addTokenFilter("lindera", "kind", "japanese_base_form")
            .addTokenFilter("lindera", "kind", "japanese_stop_tags", "args", PARTICLES)
            .build()) {
      assertAnalyzesTo(
          analyzer,
          "東京都に住んだ",
          new String[] {"東京", "都", "住む", "だ"},
          new int[] {0, 2, 4, 6},
          new int[] {2, 3, 6, 7},
          new int[] {1, 1, 2, 1});
    }
  }

  /** The parts of a compound and of an inflected word, without the particles and the endings. */
  public void testKorean() throws IOException {
    String stopTags =
        """
        {"tags": ["JKB", "JKO", "EP", "EF", "SF"]}
        """;
    try (Analyzer analyzer =
        CustomAnalyzer.builder()
            .withTokenizer("lindera", "dictionary", LinderaTestDictionary.koDicPath())
            .addTokenFilter("lindera", "kind", "korean_decompound")
            .addTokenFilter("lindera", "kind", "korean_stop_tags", "args", stopTags)
            .build()) {
      assertAnalyzesTo(
          analyzer,
          "서울특별시에서 김치를 먹었다.",
          new String[] {"서울", "특별", "시", "김치", "먹"},
          new int[] {0, 2, 4, 8, 12},
          new int[] {2, 4, 5, 10, 13},
          new int[] {1, 1, 1, 2, 2});
    }
  }

  /** The words of a text without spaces, without the stop words. */
  public void testChinese() throws IOException {
    String stopWords =
        """
        {"words": ["的", "在", "。"]}
        """;
    try (Analyzer analyzer =
        CustomAnalyzer.builder()
            .withTokenizer("lindera", "dictionary", LinderaTestDictionary.ccCedictPath())
            .addTokenFilter("lindera", "kind", "stop_words", "args", stopWords)
            .build()) {
      assertAnalyzesTo(
          analyzer,
          "我昨天在北京的图书馆看书。",
          new String[] {"我", "昨天", "北京", "图书馆", "看书"},
          new int[] {0, 1, 4, 7, 10},
          new int[] {1, 3, 6, 10, 12},
          new int[] {1, 1, 2, 2, 1});
    }
  }

  public void testMissingKind() {
    IllegalArgumentException e =
        expectThrows(IllegalArgumentException.class, () -> tokenFilterFactory("lindera"));
    assertTrue(e.getMessage(), e.getMessage().contains("kind"));
  }

  public void testWrongKindAndArgs() {
    for (String[] args :
        new String[][] {
          {"kind", "no_such_filter"},
          {"kind", "unicode_normalize", "args", "{\"kind\": \"nfkc\"}"}, // a character filter
          {"kind", "japanese_stop_tags"}, // needs arguments
          {"kind", "japanese_kana", "args", "{\"kind\": \"romaji\"}"},
          {"kind", "japanese_stop_tags", "args", "助詞"},
        }) {
      IllegalArgumentException e =
          expectThrows(IllegalArgumentException.class, () -> tokenFilterFactory("lindera", args));
      assertTrue(
          e.getMessage(), e.getMessage().contains("Cannot make the token filter " + args[1]));
      assertNotNull(e.getCause());
    }
  }

  public void testBogusArguments() {
    IllegalArgumentException e =
        expectThrows(
            IllegalArgumentException.class,
            () -> tokenFilterFactory("lindera", "kind", "lowercase", "bogusArg", "x"));
    assertTrue(e.getMessage(), e.getMessage().contains("Unknown parameters"));
  }
}
