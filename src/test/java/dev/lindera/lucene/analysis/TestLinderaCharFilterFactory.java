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
import java.io.Reader;
import java.io.StringReader;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.CharFilterFactory;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.tests.analysis.BaseTokenStreamFactoryTestCase;
import org.apache.lucene.util.BytesRef;

public class TestLinderaCharFilterFactory extends BaseTokenStreamFactoryTestCase {
  private static final String NFKC = "{\"kind\": \"nfkc\"}";

  public void testSpiName() {
    assertEquals(LinderaCharFilterFactory.class, CharFilterFactory.lookupClass("lindera"));
    assertTrue(CharFilterFactory.availableCharFilters().contains("lindera"));
  }

  public void testCreate() throws Exception {
    CharFilterFactory factory =
        charFilterFactory("lindera", "kind", "unicode_normalize", "args", NFKC);
    try (Reader reader = factory.create(new StringReader("Ｌｉｎｄｅｒａ"))) {
      char[] buffer = new char[16];
      assertEquals("Lindera", new String(buffer, 0, reader.read(buffer)));
    }
  }

  /** A filter with no arguments, which takes its defaults. */
  public void testNoArgs() throws Exception {
    CharFilterFactory factory = charFilterFactory("lindera", "kind", "japanese_iteration_mark");
    try (Reader reader = factory.create(new StringReader("時々"))) {
      char[] buffer = new char[16];
      assertEquals(2, reader.read(buffer));
    }
  }

  public void testCustomAnalyzer() throws IOException {
    try (Analyzer analyzer =
        CustomAnalyzer.builder()
            .addCharFilter("lindera", "kind", "unicode_normalize", "args", NFKC)
            .withTokenizer("lindera", "dictionary", LinderaTestDictionary.path())
            .build()) {
      assertAnalyzesTo(
          analyzer, "㍿ﾘﾝﾃﾞﾗ", new String[] {"株式会社", "リンデラ"}, new int[] {0, 1}, new int[] {1, 6});
      // A query term that is not tokenized is filtered too.
      assertEquals(new BytesRef("リンデ*"), analyzer.normalize("field", "ﾘﾝﾃﾞ＊"));
    }
  }

  public void testMissingKind() {
    IllegalArgumentException e =
        expectThrows(IllegalArgumentException.class, () -> charFilterFactory("lindera"));
    assertTrue(e.getMessage(), e.getMessage().contains("kind"));
  }

  public void testWrongKindAndArgs() {
    for (String[] args :
        new String[][] {
          {"kind", "no_such_filter"},
          {"kind", "lowercase"}, // a token filter
          {"kind", "unicode_normalize"}, // needs arguments
          {"kind", "unicode_normalize", "args", "{\"kind\": \"nfx\"}"},
          {"kind", "unicode_normalize", "args", "nfkc"},
        }) {
      IllegalArgumentException e =
          expectThrows(IllegalArgumentException.class, () -> charFilterFactory("lindera", args));
      assertTrue(
          e.getMessage(), e.getMessage().contains("Cannot make the character filter " + args[1]));
      assertNotNull(e.getCause());
    }
  }

  public void testBogusArguments() {
    IllegalArgumentException e =
        expectThrows(
            IllegalArgumentException.class,
            () ->
                charFilterFactory(
                    "lindera", "kind", "unicode_normalize", "args", NFKC, "bogusArg", "x"));
    assertTrue(e.getMessage(), e.getMessage().contains("Unknown parameters"));
  }
}
