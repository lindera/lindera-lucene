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
import dev.lindera.UserDictionary;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.List;
import java.util.Set;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.util.BytesRef;

public class TestLinderaKoreanAnalyzer extends LinderaAnalyzerTestCase {
  @Override
  String dictionaryPath() {
    return LinderaTestDictionary.koDicPath();
  }

  @Override
  Analyzer create(Dictionary dictionary) {
    return new LinderaKoreanAnalyzer(dictionary);
  }

  @Override
  CustomAnalyzer custom() throws IOException {
    return CustomAnalyzer.builder()
        .addCharFilter("linderaKoreanNormalize")
        .withTokenizer("lindera", "dictionary", dictionaryPath())
        .addTokenFilter("linderaKoreanDecompound")
        .addTokenFilter("linderaKoreanReadingForm")
        .addTokenFilter("linderaKoreanStopTags")
        .addTokenFilter("linderaPunctuation")
        .addTokenFilter("lowercase")
        .build();
  }

  @Override
  List<String> texts() {
    return List.of(
        "“서울특별시”에서 (김치)를 먹었다!? Ｌｕｃｅｎｅ＋大韓民國… 100㎞ 끝.",
        "서울ㆍ부산·대구",
        "재밌다ㅋㅋㅋ ㅠㅠ",
        "서울",
        "갔다",
        "에서",
        "ㆍ",
        "ㅋ",
        "民國",
        "Ａ",
        "㉠",
        "(",
        "!",
        "😀",
        " ");
  }

  private Analyzer analyzer(Set<String> stopTags, CharArraySet stopWords) {
    try (Dictionary dictionary = Dictionary.load(dictionaryPath())) {
      return new LinderaKoreanAnalyzer(dictionary, null, stopTags, stopWords);
    }
  }

  public void testDefaults() throws IOException {
    try (Analyzer analyzer = analyzer()) {
      // The compound and the inflected word are split, and the particles, the endings and the full
      // stop removed.
      assertAnalyzesTo(
          analyzer,
          "서울특별시에서 김치를 먹었다. 갔다",
          new String[] {"서울", "특별", "시", "김치", "먹", "가"},
          new int[] {0, 2, 4, 8, 12, 17},
          new int[] {2, 4, 5, 10, 13, 18},
          new int[] {1, 1, 1, 2, 2, 4});
      // The reading of the Hanja, the half-width letters and the lower case.
      assertAnalyzesTo(
          analyzer,
          "大韓民國의 Ｓｅａｒｃｈ",
          new String[] {"대한", "민국", "search"},
          new int[] {0, 2, 6},
          new int[] {2, 4, 12},
          new int[] {1, 1, 2});
    }
  }

  /** The letters that stand alone, which NFKC would change, and the letter that is a middle dot. */
  public void testLetters() throws IOException {
    try (Analyzer analyzer = analyzer()) {
      assertAnalyzesTo(
          analyzer,
          "서울ㆍ부산·대구",
          new String[] {"서울", "부산", "대구"},
          new int[] {0, 3, 6},
          new int[] {2, 5, 8},
          new int[] {1, 2, 2});
      // An interjection of ko-dic, which is removed.
      assertAnalyzesTo(analyzer, "재밌다ㅋㅋㅋ", new String[] {"재밌"});
      assertAnalyzesTo(analyzer, "재밌다\uFFBB\uFFBB\uFFBB", new String[] {"재밌"});
      assertAnalyzesTo(analyzer, "자음 ㄱ과 모음", new String[] {"자음", "ㄱ", "모음"});
      // The filler, a blank that Java takes for a letter.
      assertAnalyzesTo(
          analyzer,
          "서울\u3164부산",
          new String[] {"서울", "부산"},
          new int[] {0, 3},
          new int[] {2, 5},
          new int[] {1, 1});
      assertAnalyzesTo(analyzer, "\u3164", new String[] {});
      // The other characters of NFKC, and the syllables that it composes.
      assertAnalyzesTo(analyzer, "100㎞를", new String[] {"100", "km"});
      assertAnalyzesTo(
          analyzer,
          Normalizer.normalize("서울의 도서관", Normalizer.Form.NFD),
          new String[] {"서울", "도서", "관"},
          new int[] {0, 8, 12},
          new int[] {5, 12, 15},
          new int[] {1, 2, 1});
    }
  }

  /** What is removed at the end counts in the positions, for the next value of the field. */
  public void testRemoved() throws IOException {
    try (Analyzer analyzer = analyzer();
        TokenStream stream = analyzer.tokenStream("field", "책을 읽었다.")) {
      assertTokenStreamContents(
          stream,
          new String[] {"책", "읽"},
          new int[] {0, 3},
          new int[] {1, 4},
          null,
          new int[] {1, 2},
          new int[] {1, 1},
          7,
          3,
          null,
          true,
          null);
    }
    assertTrue(findsPhrase("서울 부산", "서울 부산"));
    assertFalse(findsPhrase("서울 부산", "서울, 부산"));
    assertFalse(findsPhrase("서울 부산", "서울과 부산"));
    assertFalse(findsPhrase("서울 부산", "서울.", "부산"));
  }

  public void testStopTags() throws IOException {
    try (Analyzer analyzer = analyzer(Set.of("NNP", "EP"), CharArraySet.EMPTY_SET)) {
      assertAnalyzesTo(
          analyzer,
          "서울에 갔다",
          new String[] {"에", "가", "다"},
          new int[] {2, 4, 5},
          new int[] {3, 5, 6},
          new int[] {2, 1, 2});
    }
    // A tag is compared as a whole, and with the parts of a word.
    for (Set<String> none : List.of(Set.<String>of(), Set.of("NNP,지명", "VV+EP", "J"))) {
      try (Analyzer analyzer = analyzer(none, CharArraySet.EMPTY_SET)) {
        assertAnalyzesTo(analyzer, "서울에 갔다", new String[] {"서울", "에", "가", "았", "다"});
      }
    }
  }

  /** The stop words are compared with the terms of the index. */
  public void testStopWords() throws IOException {
    CharArraySet stopWords = new CharArraySet(List.of("가", "the", "민국"), false);
    try (Analyzer analyzer = analyzer(LinderaKoreanAnalyzer.getDefaultStopTags(), stopWords)) {
      assertAnalyzesTo(
          analyzer,
          "Ｔｈｅ 서울 民國 갔다 부산",
          new String[] {"서울", "부산"},
          new int[] {4, 13},
          new int[] {6, 15},
          new int[] {2, 5});
    }
  }

  /** A word with a part of speech and a reading, and one that is a compound word. */
  public void testUserDictionary() throws IOException {
    assertUserDictionary(
        "하네다공항,NNP,하네다공항\n", "하네다공항에서", new String[] {"하네다공항"}, new int[] {0}, new int[] {5});
    assertUserDictionary(
        "세종시,1789,3553,-10000,NNP,지명,F,세종시,Compound,*,*,세종/NNP/*+시/NNG/*\n",
        "세종시로",
        new String[] {"세종", "시"},
        new int[] {0, 2},
        new int[] {2, 3});
  }

  private void assertUserDictionary(
      String csv, String text, String[] terms, int[] starts, int[] ends) throws IOException {
    try (Analyzer analyzer = analyzer()) {
      assertNotEquals(
          List.of(terms),
          LinderaTestTokens.lines(analyzer, text).stream()
              .map(line -> line.split(" ")[0])
              .toList());
    }
    Path file = createTempFile("userdic", ".csv");
    Files.writeString(file, csv);
    Analyzer analyzer;
    try (Dictionary dictionary = Dictionary.load(dictionaryPath());
        UserDictionary userDictionary = UserDictionary.loadFor(file.toString(), dictionary)) {
      analyzer =
          new LinderaKoreanAnalyzer(
              dictionary,
              userDictionary,
              LinderaKoreanAnalyzer.getDefaultStopTags(),
              CharArraySet.EMPTY_SET);
    }
    try (analyzer) {
      assertAnalyzesTo(analyzer, text, terms, starts, ends);
    }
  }

  /** The default stop tags are those of the KoreanPartOfSpeechStopFilter of Lucene. */
  public void testDefaultStopTags() {
    assertEquals(30, LinderaKoreanAnalyzer.getDefaultStopTags().size());
    expectThrows(
        UnsupportedOperationException.class,
        () -> LinderaKoreanAnalyzer.getDefaultStopTags().clear());
  }

  /** A query term that is not tokenized gets the characters and the lower case of the index. */
  public void testNormalize() throws IOException {
    try (Analyzer analyzer = analyzer()) {
      assertEquals(new BytesRef("search"), analyzer.normalize("field", "Ｓｅａｒｃｈ"));
      assertEquals(new BytesRef("km"), analyzer.normalize("field", "㎞"));
      assertEquals(new BytesRef("ㅠㅠ"), analyzer.normalize("field", "ㅠㅠ"));
      assertAnalyzesTo(analyzer, "ㅠㅠ", new String[] {"ㅠㅠ"});
      assertEquals(
          new BytesRef("서울"),
          analyzer.normalize("field", Normalizer.normalize("서울", Normalizer.Form.NFD)));
    }
  }
}
