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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.TokenizerFactory;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.tests.analysis.BaseTokenStreamFactoryTestCase;

public class TestLinderaTokenizerFactory extends BaseTokenStreamFactoryTestCase {

  public void testSpiName() {
    assertEquals(LinderaTokenizerFactory.class, TokenizerFactory.lookupClass("lindera"));
    assertTrue(TokenizerFactory.availableTokenizers().contains("lindera"));
  }

  public void testCreate() throws Exception {
    TokenizerFactory factory =
        tokenizerFactory("lindera", "dictionary", LinderaTestDictionary.path());
    Tokenizer tokenizer = factory.create(newAttributeFactory());
    tokenizer.setReader(new StringReader("東京都に住む"));
    assertTokenStreamContents(
        tokenizer,
        new String[] {"東京", "都", "に", "住む"},
        new int[] {0, 2, 3, 4},
        new int[] {2, 3, 4, 6});
  }

  public void testDecomposeMode() throws Exception {
    TokenizerFactory factory =
        tokenizerFactory(
            "lindera", "dictionary", LinderaTestDictionary.path(), "mode", "decompose");
    Tokenizer tokenizer = factory.create(newAttributeFactory());
    tokenizer.setReader(new StringReader("関西国際空港"));
    assertTokenStreamContents(tokenizer, new String[] {"関西", "国際", "空港"});
  }

  /** A word of the user dictionary is one token, which the dictionary would split. */
  public void testUserDictionary() throws Exception {
    Path userDictionary = createTempFile("userdic", ".csv");
    Files.writeString(userDictionary, "トートバッグ限定,カスタム名詞,トートバッグゲンテイ\n", StandardCharsets.UTF_8);
    TokenizerFactory factory =
        tokenizerFactory(
            "lindera",
            "dictionary",
            LinderaTestDictionary.path(),
            "userDictionary",
            userDictionary.toString());
    Tokenizer tokenizer = factory.create(newAttributeFactory());
    tokenizer.setReader(new StringReader("関西国際空港トートバッグ限定"));
    assertTokenStreamContents(tokenizer, new String[] {"関西国際空港", "トートバッグ限定"});
  }

  public void testCustomAnalyzer() throws IOException {
    try (Analyzer analyzer =
        CustomAnalyzer.builder()
            .withTokenizer("lindera", "dictionary", LinderaTestDictionary.path())
            .build()) {
      assertAnalyzesTo(
          analyzer,
          "関西国際空港限定トートバッグ",
          new String[] {"関西国際空港", "限定", "トートバッグ"},
          new int[] {0, 6, 8},
          new int[] {6, 8, 14});
    }
  }

  public void testMissingDictionary() {
    IllegalArgumentException e =
        expectThrows(IllegalArgumentException.class, () -> tokenizerFactory("lindera"));
    assertTrue(e.getMessage(), e.getMessage().contains("dictionary"));
  }

  public void testDictionaryNotFound() throws IOException {
    Path missing = createTempDir().resolve("no-such-dictionary");
    IllegalArgumentException e =
        expectThrows(
            IllegalArgumentException.class,
            () -> tokenizerFactory("lindera", "dictionary", missing.toString()));
    assertTrue(e.getMessage(), e.getMessage().contains(missing.toString()));
  }

  public void testUserDictionaryNotFound() throws IOException {
    Path missing = createTempDir().resolve("no-such-userdic.csv");
    IllegalArgumentException e =
        expectThrows(
            IllegalArgumentException.class,
            () ->
                tokenizerFactory(
                    "lindera",
                    "dictionary",
                    LinderaTestDictionary.path(),
                    "userDictionary",
                    missing.toString()));
    assertTrue(e.getMessage(), e.getMessage().contains(missing.toString()));
  }

  public void testUnknownMode() {
    IllegalArgumentException e =
        expectThrows(
            IllegalArgumentException.class,
            () ->
                tokenizerFactory(
                    "lindera", "dictionary", LinderaTestDictionary.path(), "mode", "search"));
    assertTrue(e.getMessage(), e.getMessage().contains("search"));
  }

  public void testBogusArguments() {
    IllegalArgumentException e =
        expectThrows(
            IllegalArgumentException.class,
            () ->
                tokenizerFactory(
                    "lindera", "dictionary", LinderaTestDictionary.path(), "bogusArg", "x"));
    assertTrue(e.getMessage(), e.getMessage().contains("Unknown parameters"));
  }
}
