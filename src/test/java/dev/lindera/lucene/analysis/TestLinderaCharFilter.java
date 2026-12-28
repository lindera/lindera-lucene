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

import dev.lindera.CharacterFilter;
import dev.lindera.Dictionary;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import java.util.function.UnaryOperator;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.CharFilter;
import org.apache.lucene.analysis.charfilter.MappingCharFilter;
import org.apache.lucene.analysis.charfilter.NormalizeCharMap;
import org.apache.lucene.tests.analysis.BaseTokenStreamTestCase;
import org.junit.AfterClass;
import org.junit.BeforeClass;

public class TestLinderaCharFilter extends BaseTokenStreamTestCase {
  private static dev.lindera.Tokenizer lindera;
  private static CharacterFilter nfkc;

  @BeforeClass
  public static void beforeClass() {
    try (Dictionary dictionary = Dictionary.load(LinderaTestDictionary.path())) {
      lindera = dev.lindera.Tokenizer.create(dictionary);
    }
    nfkc = CharacterFilter.create("unicode_normalize", "{\"kind\": \"nfkc\"}");
  }

  @AfterClass
  public static void afterClass() {
    lindera.close();
    nfkc.close();
    lindera = null;
    nfkc = null;
  }

  /** An analyzer of the tokenizer, with character filters around the reader. */
  private static Analyzer analyzer(UnaryOperator<Reader> filters) {
    return new Analyzer() {
      @Override
      protected TokenStreamComponents createComponents(String fieldName) {
        return new TokenStreamComponents(new LinderaTokenizer(newAttributeFactory(), lindera));
      }

      @Override
      protected Reader initReader(String fieldName, Reader reader) {
        return filters.apply(reader);
      }
    };
  }

  /** Checks the filtered text, and where each of its offsets is in the text. */
  private static void assertFilters(
      CharacterFilter filter, String text, String expected, int... offsets) throws IOException {
    try (CharFilter reader = new LinderaCharFilter(new StringReader(text), filter)) {
      StringBuilder filtered = new StringBuilder();
      char[] buffer = new char[3];
      for (int read = reader.read(buffer, 1, 2); read != -1; read = reader.read(buffer, 1, 2)) {
        filtered.append(buffer, 1, read);
      }
      assertEquals(expected, filtered.toString());
      assertEquals("the end is read again", -1, reader.read());
      int[] corrected = new int[expected.length() + 1];
      for (int i = 0; i < corrected.length; i++) {
        corrected[i] = reader.correctOffset(i);
      }
      assertEquals(Arrays.toString(offsets), Arrays.toString(corrected));
    }
  }

  /** The offsets inside a replacement that is longer are the start of what it replaces. */
  public void testUnicodeNormalize() throws IOException {
    assertFilters(nfkc, "Ａ㍿の", "A株式会社の", 0, 1, 1, 1, 1, 2, 3);
    assertFilters(nfkc, "ｶﾞ𠮷", "ガ𠮷", 0, 2, 3, 4);
  }

  /** A text that is deleted counts to what comes before it: 本 starts after の. */
  public void testMapping() throws IOException {
    try (CharacterFilter filter =
        CharacterFilter.create("mapping", "{\"mapping\": {\"リンデラ\": \"L\", \"の\": \"\"}}")) {
      assertFilters(filter, "𠮷リンデラの本", "𠮷L本", 0, 1, 2, 7, 8);
    }
  }

  public void testRegex() throws IOException {
    try (CharacterFilter filter =
        CharacterFilter.create("regex", "{\"pattern\": \"\\\\s+\", \"replacement\": \" \"}")) {
      assertFilters(filter, "東京   都", "東京 都", 0, 1, 2, 5, 6);
    }
  }

  /** The offsets around the texts that are deleted are those of the filter of Lucene. */
  public void testDeletedAsLucene() throws IOException {
    NormalizeCharMap.Builder builder = new NormalizeCharMap.Builder();
    builder.add("<b>", "");
    builder.add("</b>", "");
    NormalizeCharMap map = builder.build();
    try (CharacterFilter filter =
        CharacterFilter.create("mapping", "{\"mapping\": {\"<b>\": \"\", \"</b>\": \"\"}}")) {
      for (UnaryOperator<Reader> filters :
          List.<UnaryOperator<Reader>>of(
              reader -> new LinderaCharFilter(reader, filter),
              reader -> new MappingCharFilter(map, reader))) {
        try (Analyzer analyzer = analyzer(filters)) {
          assertAnalyzesTo(
              analyzer,
              "<b>東京</b>都",
              new String[] {"東京", "都"},
              new int[] {3, 9},
              new int[] {9, 10});
          assertAnalyzesTo(analyzer, "東京</b>", new String[] {"東京"}, new int[] {0}, new int[] {6});
        }
      }
    }
  }

  /** The end of the filtered text is the end of the text, also when its last part is deleted. */
  public void testDeletedAtEnd() throws IOException {
    try (CharacterFilter filter =
            CharacterFilter.create("regex", "{\"pattern\": \"<[^>]*>\", \"replacement\": \"\"}");
        Analyzer analyzer = analyzer(reader -> new LinderaCharFilter(reader, filter))) {
      assertFilters(filter, "東京<br>", "東京", 0, 1, 6);
      assertFilters(filter, "<br>", "", 4);
      assertAnalyzesTo(analyzer, "東京<br>", new String[] {"東京"}, new int[] {0}, new int[] {6});
    }
  }

  public void testJapaneseIterationMark() throws IOException {
    try (CharacterFilter filter =
        CharacterFilter.create(
            "japanese_iteration_mark", "{\"normalize_kanji\": true, \"normalize_kana\": true}")) {
      assertFilters(filter, "時々", "時時", 0, 1, 2);
    }
  }

  public void testEmpty() throws IOException {
    assertFilters(nfkc, "", "", 0);
  }

  /** A read of no characters reads none, also at the end of the text. */
  public void testReadNothing() throws IOException {
    try (Reader reader = new LinderaCharFilter(new StringReader(""), nfkc)) {
      assertEquals(0, reader.read(new char[1], 0, 0));
      assertEquals(-1, reader.read(new char[1], 0, 1));
    }
  }

  /** A lone surrogate, which lindera-java refuses, becomes the replacement character. */
  public void testLoneSurrogates() throws IOException {
    char high = (char) 0xD800;
    char low = (char) 0xDC00;
    char replacement = (char) 0xFFFD;
    assertFilters(
        nfkc, "Ａ" + high + "Ｂ" + low, "A" + replacement + "B" + replacement, 0, 1, 2, 3, 4);
  }

  /** The offsets of the tokens point into the text, through the filter. */
  public void testOffsets() throws IOException {
    try (Analyzer analyzer = analyzer(reader -> new LinderaCharFilter(reader, nfkc))) {
      assertAnalyzesTo(
          analyzer,
          "㍿ﾘﾝﾃﾞﾗの本",
          new String[] {"株式会社", "リンデラ", "の", "本"},
          new int[] {0, 1, 6, 7},
          new int[] {1, 6, 7, 8});
    }
  }

  /** The offsets go through character filters of Lucene and of Lindera, in either order. */
  public void testOffsetsThroughSeveralFilters() throws IOException {
    NormalizeCharMap.Builder builder = new NormalizeCharMap.Builder();
    builder.add("関空", "関西国際空港");
    NormalizeCharMap map = builder.build();
    for (UnaryOperator<Reader> filters :
        List.<UnaryOperator<Reader>>of(
            reader -> new LinderaCharFilter(new MappingCharFilter(map, reader), nfkc),
            reader -> new MappingCharFilter(map, new LinderaCharFilter(reader, nfkc)))) {
      try (Analyzer analyzer = analyzer(filters)) {
        assertAnalyzesTo(
            analyzer,
            "㍿関空ｶﾞﾑ",
            new String[] {"株式会社", "関西国際空港", "ガム"},
            new int[] {0, 1, 3},
            new int[] {1, 3, 6});
      }
    }
  }

  /** A filter that is closed fails the read, with the exception of lindera-java. */
  public void testClosedLinderaFilter() throws IOException {
    CharacterFilter closed = CharacterFilter.create("unicode_normalize", "{\"kind\": \"nfc\"}");
    closed.close();
    try (Reader reader = new LinderaCharFilter(new StringReader("東京"), closed)) {
      expectThrows(IllegalStateException.class, reader::read);
    }
  }

  public void testRandomStrings() throws IOException {
    try (Analyzer analyzer = analyzer(reader -> new LinderaCharFilter(reader, nfkc))) {
      checkRandomData(random(), analyzer, 200 * RANDOM_MULTIPLIER);
      checkRandomData(random(), analyzer, 3 * RANDOM_MULTIPLIER, 8192);
    }
  }
}
