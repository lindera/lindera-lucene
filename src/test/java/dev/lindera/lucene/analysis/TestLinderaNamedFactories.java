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
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.apache.lucene.analysis.AbstractAnalysisFactory;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.CharFilterFactory;
import org.apache.lucene.analysis.TokenFilterFactory;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.analysis.util.FilesystemResourceLoader;
import org.apache.lucene.tests.analysis.BaseTokenStreamTestCase;
import org.apache.lucene.util.BytesRef;

/** The factories that have a name for one filter of Lindera, and plain arguments. */
public class TestLinderaNamedFactories extends BaseTokenStreamTestCase {
  /**
   * A factory with its arguments, the same filter for the generic factory, and a text it changes.
   *
   * @param name the name of the factory
   * @param args its arguments, the names and the values, separated by spaces
   * @param kind the name of the filter in Lindera
   * @param json the arguments of the filter in Lindera
   * @param text a Korean text for a filter for Korean, and a Japanese one for the others
   */
  private record Case(String name, String args, String kind, String json, String text) {
    String[] argArray() {
      return args.isEmpty() ? new String[0] : args.split(" ");
    }

    boolean korean() {
      return name.startsWith("linderaKorean");
    }
  }

  private static final String JAPANESE = "東京で本を読んだ。";
  private static final String KOREAN = "서울특별시에서 김치를 먹었다.";
  private static final String MARKS = "時々こゝろ";
  private static final String KATAKANA = "コピーのサーバーとコンピューター";

  private static final List<Case> CHAR_FILTERS =
      List.of(
          new Case("linderaUnicodeNormalize", "", "unicode_normalize", "{'kind': 'nfkc'}", "㍿のﾎﾃﾙ"),
          new Case(
              "linderaUnicodeNormalize", "kind nfd", "unicode_normalize", "{'kind': 'nfd'}", "ガム"),
          new Case(
              "linderaJapaneseIterationMark",
              "",
              "japanese_iteration_mark",
              "{'normalize_kanji': true, 'normalize_kana': true}",
              MARKS),
          new Case(
              "linderaJapaneseIterationMark",
              "normalizeKanji false",
              "japanese_iteration_mark",
              "{'normalize_kanji': false, 'normalize_kana': true}",
              MARKS),
          new Case(
              "linderaJapaneseIterationMark",
              "normalizeKanji true normalizeKana false",
              "japanese_iteration_mark",
              "{'normalize_kanji': true, 'normalize_kana': false}",
              MARKS));

  private static final List<Case> TOKEN_FILTERS =
      List.of(
          new Case("linderaJapaneseBaseForm", "", "japanese_base_form", "{}", JAPANESE),
          new Case("linderaJapaneseReadingForm", "", "japanese_reading_form", "{}", JAPANESE),
          new Case(
              "linderaJapaneseStopTags",
              "tags particles_ja.txt",
              "japanese_stop_tags",
              "{'tags': ['助詞,格助詞,一般']}",
              JAPANESE),
          new Case(
              "linderaJapaneseKeepTags",
              "tags particles_ja.txt",
              "japanese_keep_tags",
              "{'tags': ['助詞,格助詞,一般']}",
              JAPANESE),
          new Case(
              "linderaJapaneseCompoundWord",
              "tags numbers_ja.txt",
              "japanese_compound_word",
              "{'tags': ['名詞,数']}",
              "一二三円"),
          new Case(
              "linderaJapaneseCompoundWord",
              "tags numbers_ja.txt,counters_ja.txt newTag 名詞,数",
              "japanese_compound_word",
              "{'tags': ['名詞,数', '名詞,接尾,助数詞'], 'new_tag': '名詞,数'}",
              "一二三円"),
          // 京 is a name here, and not a number.
          new Case("linderaJapaneseNumber", "", "japanese_number", "{}", "京の五円"),
          new Case(
              "linderaJapaneseNumber",
              "tags numbers_ja.txt",
              "japanese_number",
              "{'tags': ['名詞,数']}",
              "京の五円"),
          new Case(
              "linderaJapaneseKatakanaStem", "", "japanese_katakana_stem", "{'min': 3}", KATAKANA),
          new Case(
              "linderaJapaneseKatakanaStem",
              "min 5",
              "japanese_katakana_stem",
              "{'min': 5}",
              KATAKANA),
          new Case(
              "linderaJapaneseKana",
              "kind hiragana",
              "japanese_kana",
              "{'kind': 'hiragana'}",
              "コーヒーを飲む"),
          new Case(
              "linderaJapaneseKana",
              "kind katakana",
              "japanese_kana",
              "{'kind': 'katakana'}",
              "コーヒーを飲む"),
          new Case("linderaKoreanReadingForm", "", "korean_reading_form", "{}", "大韓民國 만세"),
          new Case(
              "linderaKoreanStopTags",
              "tags particles_ko.txt",
              "korean_stop_tags",
              "{'tags': ['JKB', 'JKO']}",
              KOREAN),
          new Case(
              "linderaKoreanKeepTags",
              "tags particles_ko.txt",
              "korean_keep_tags",
              "{'tags': ['JKB', 'JKO']}",
              KOREAN),
          new Case(
              "linderaKoreanCompoundWord",
              "tags numbers_ko.txt",
              "korean_compound_word",
              "{'tags': ['SN', 'NR']}",
              "10만 원"),
          new Case(
              "linderaKoreanCompoundWord",
              "tags numbers_ko.txt newTag NR",
              "korean_compound_word",
              "{'tags': ['SN', 'NR'], 'new_tag': 'NR'}",
              "10만 원"),
          // 이 is a particle here, and not the number 2.
          new Case("linderaKoreanNumber", "", "korean_number", "{}", "일이 많다 10만 원"),
          new Case(
              "linderaKoreanNumber",
              "tags subject_ko.txt",
              "korean_number",
              "{'tags': ['JKS']}",
              "일이 많다 10만 원"),
          new Case(
              "linderaKoreanDecompound",
              "",
              "korean_decompound",
              "{'mode': 'discard', 'types': ['Compound', 'Inflect', 'Preanalysis']}",
              "서울특별시에서 갔다"),
          new Case(
              "linderaKoreanDecompound",
              "mode mixed types Compound,Preanalysis",
              "korean_decompound",
              "{'mode': 'mixed', 'types': ['Compound', 'Preanalysis']}",
              "서울특별시에서 갔다"));

  /** The names whose tests are not made of {@link #CHAR_FILTERS} and {@link #TOKEN_FILTERS}. */
  private static final List<String> OTHER_NAMES =
      List.of(
          "lindera", // TestLinderaTokenFilterFactory, TestLinderaCharFilterFactory
          "linderaPunctuation", // TestLinderaPunctuationFilter
          "linderaKoreanNormalize", // testKoreanNormalize
          "linderaJapaneseDependency", // testDependencies
          "linderaJapaneseDependencyPair");

  /** Makes the files that the arguments of the tables name. */
  private static Path files() throws IOException {
    Path directory = createTempDir("tags");
    Files.writeString(directory.resolve("numbers_ja.txt"), "名詞,数\n");
    Files.writeString(directory.resolve("counters_ja.txt"), "名詞,接尾,助数詞\n");
    Files.writeString(directory.resolve("particles_ja.txt"), "# で, を\n\n  助詞,格助詞,一般  \n");
    Files.writeString(directory.resolve("numbers_ko.txt"), "SN\r\nNR\r\n");
    Files.writeString(directory.resolve("particles_ko.txt"), "JKB\n#JX\nJKO");
    Files.writeString(directory.resolve("subject_ko.txt"), "JKS");
    return directory;
  }

  private static CustomAnalyzer.Builder tokenizer(Path files, boolean korean) throws IOException {
    return CustomAnalyzer.builder(files)
        .withTokenizer(
            "lindera",
            "dictionary",
            korean ? LinderaTestDictionary.koDicPath() : LinderaTestDictionary.path());
  }

  /** The names give what the generic factories give, with the same arguments. */
  public void testSameAsTheGenericFactories() throws IOException {
    Path files = files();
    for (List<Case> cases : List.of(CHAR_FILTERS, TOKEN_FILTERS)) {
      for (Case c : cases) {
        CustomAnalyzer.Builder named = tokenizer(files, c.korean());
        CustomAnalyzer.Builder generic = tokenizer(files, c.korean());
        String[] genericArgs = {"kind", c.kind, "args", c.json.replace('\'', '"')};
        if (cases == CHAR_FILTERS) {
          named.addCharFilter(c.name, c.argArray());
          generic.addCharFilter("lindera", genericArgs);
        } else {
          named.addTokenFilter(c.name, c.argArray());
          generic.addTokenFilter("lindera", genericArgs);
        }
        try (Analyzer plain = tokenizer(files, c.korean()).build();
            Analyzer expected = generic.build();
            Analyzer actual = named.build()) {
          List<String> lines = LinderaTestTokens.lines(actual, c.text);
          assertEquals(c.toString(), LinderaTestTokens.lines(expected, c.text), lines);
          assertNotEquals(c + " changes nothing", LinderaTestTokens.lines(plain, c.text), lines);
          // A query term that is not tokenized is filtered by the character filters too.
          assertEquals(
              c.toString(), expected.normalize("field", c.text), actual.normalize("field", c.text));
        }
      }
    }
  }

  /** Each name of the services is one of a table, and the class of a name is that of the name. */
  public void testNames() throws ReflectiveOperationException {
    TreeSet<String> tested = new TreeSet<>(OTHER_NAMES);
    CHAR_FILTERS.forEach(c -> tested.add(c.name));
    TOKEN_FILTERS.forEach(c -> tested.add(c.name));
    Map<String, Class<? extends AbstractAnalysisFactory>> classes = classes();
    assertEquals(tested, new TreeSet<>(classes.keySet()));
    for (Map.Entry<String, Class<? extends AbstractAnalysisFactory>> entry : classes.entrySet()) {
      Class<?> factory = entry.getValue();
      assertEquals(entry.getKey(), factory.getField("NAME").get(null));
      if (!entry.getKey().equals("lindera")) {
        String name = factory.getSimpleName().replaceFirst("(Char)?FilterFactory$", "");
        assertEquals("l" + name.substring(1), entry.getKey());
      }
      InvocationTargetException e =
          expectThrows(
              InvocationTargetException.class, () -> factory.getConstructor().newInstance());
      assertTrue(factory.getName(), e.getCause() instanceof UnsupportedOperationException);
    }
  }

  /** The factories of the character filters and the token filters of this library, by name. */
  private static Map<String, Class<? extends AbstractAnalysisFactory>> classes() {
    Map<String, Class<? extends AbstractAnalysisFactory>> classes = new HashMap<>();
    for (String name : CharFilterFactory.availableCharFilters()) {
      if (name.startsWith("lindera")) {
        classes.put(name, CharFilterFactory.lookupClass(name));
      }
    }
    for (String name : TokenFilterFactory.availableTokenFilters()) {
      if (name.startsWith("lindera")) {
        classes.put(name, TokenFilterFactory.lookupClass(name));
      }
    }
    return classes;
  }

  /**
   * NFKC for each character, but for the letters of Hangul that stand alone. Their names tell which
   * letter a half-width one, or one in a circle or in parentheses, is.
   */
  public void testKoreanNormalize() throws IOException {
    StringBuilder text = new StringBuilder();
    List<String> expected = new ArrayList<>();
    int letters = 0;
    for (int c = 0; c <= Character.MAX_CODE_POINT; c++) {
      // Java and Lindera can have different versions of Unicode.
      if (!Character.isDefined(c) || Character.getType(c) == Character.SURROGATE || c == '\n') {
        continue;
      }
      String character = Character.toString(c);
      String normal = letter(c);
      if (normal == null) {
        normal = Normalizer.normalize(character, Normalizer.Form.NFKC);
      } else {
        letters++;
      }
      text.append(character).append('\n');
      expected.add(normal);
    }
    // Those of Hangul Compatibility Jamo, the half-width ones, and those in a circle and in
    // parentheses.
    assertEquals(94 + 52 + 14 + 14, letters);
    CharFilterFactory factory =
        CharFilterFactory.forName("linderaKoreanNormalize", new HashMap<>());
    try (Reader reader = factory.create(new StringReader(text.toString()))) {
      List<String> actual = List.of(readAll(reader).split("\n"));
      assertEquals(expected.size(), actual.size());
      for (int i = 0; i < expected.size(); i++) {
        assertEquals(expected.get(i), actual.get(i));
      }
    }
    IllegalArgumentException e =
        expectThrows(
            IllegalArgumentException.class,
            () ->
                CharFilterFactory.forName(
                    "linderaKoreanNormalize", new HashMap<>(Map.of("kind", "nfc"))));
    assertTrue(e.getMessage(), e.getMessage().contains("Unknown parameters: {kind=nfc}"));
  }

  /** What a letter of Hangul that stands alone becomes, or null for any other character. */
  private static String letter(int c) {
    if (c == 0x318D) {
      return "·";
    }
    if (c == 0x3164 || c == 0xFFA0) { // the filler, which is a blank
      return " ";
    }
    if (c >= 0x3131 && c <= 0x318E) {
      return Character.toString(c);
    }
    String name = String.valueOf(Character.getName(c));
    for (String prefix :
        List.of("HALFWIDTH HANGUL LETTER ", "CIRCLED HANGUL ", "PARENTHESIZED HANGUL ")) {
      if (name.startsWith(prefix)) {
        for (int letter = 0x3131; letter <= 0x318E; letter++) {
          if (Character.getName(letter)
              .equals("HANGUL LETTER " + name.substring(prefix.length()))) {
            String text = Character.toString(letter);
            return prefix.startsWith("P") ? "(" + text + ")" : text;
          }
        }
      }
    }
    return null;
  }

  private static String readAll(Reader reader) throws IOException {
    StringWriter text = new StringWriter();
    reader.transferTo(text);
    return text.toString();
  }

  /** The offsets go back through both filters: ㎞ becomes 2 characters, and a syllable is one. */
  public void testKoreanNormalizeOffsets() throws IOException {
    CharFilterFactory factory =
        CharFilterFactory.forName("linderaKoreanNormalize", new HashMap<>());
    String syllable = Normalizer.normalize("울", Normalizer.Form.NFD);
    assertEquals(3, syllable.length());
    try (LinderaCharFilter filter =
        (LinderaCharFilter) factory.create(new StringReader("㎞" + syllable + "ㅋ"))) {
      assertEquals("km울ㅋ", readAll(filter));
      assertEquals(0, filter.correctOffset(0));
      assertEquals(1, filter.correctOffset(2));
      assertEquals(4, filter.correctOffset(3));
      assertEquals(5, filter.correctOffset(4));
    }
  }

  /** With no files, the stop tags remove the particles, the endings and the marks. */
  public void testDefaultStopTags() throws IOException {
    try (Analyzer japanese =
            CustomAnalyzer.builder()
                .withTokenizer("lindera", "dictionary", LinderaTestDictionary.path())
                .addTokenFilter("linderaJapaneseStopTags")
                .build();
        Analyzer korean =
            CustomAnalyzer.builder()
                .withTokenizer("lindera", "dictionary", LinderaTestDictionary.koDicPath())
                .addTokenFilter("linderaKoreanDecompound")
                .addTokenFilter("linderaKoreanStopTags")
                .addTokenFilter("linderaPunctuation")
                .build()) {
      assertAnalyzesTo(
          japanese,
          "しかし、東京で本を買いました。",
          new String[] {"東京", "本", "買い"},
          new int[] {4, 7, 9},
          new int[] {6, 8, 11},
          new int[] {3, 2, 2});
      assertAnalyzesTo(
          korean,
          "서울특별시에서 김치를 먹었다. 갔다",
          new String[] {"서울", "특별", "시", "김치", "먹", "가"},
          new int[] {0, 2, 4, 8, 12, 17},
          new int[] {2, 4, 5, 10, 13, 18},
          new int[] {1, 1, 1, 2, 2, 4});
    }
    // Those of KoreanPartOfSpeechStopFilter.
    assertEquals(30, LinderaDefaults.KOREAN_STOP_TAGS.size());
  }

  /** The filter that finds the dependencies, and the one that makes pairs of them. */
  public void testDependencies() throws IOException {
    String text = "東西銀行の支店で頭痛を治す7議席の党";
    String model = LinderaTestDictionary.dependencyModel();
    try (Analyzer dependencies =
            tokenizer(files(), false)
                .addTokenFilter("linderaJapaneseDependency", "model", model)
                .build();
        Analyzer pairs =
            tokenizer(files(), false)
                .addTokenFilter("linderaJapaneseDependency", "model", model)
                .addTokenFilter("linderaJapaneseDependencyPair")
                .build();
        Analyzer changed =
            tokenizer(files(), false)
                .addTokenFilter("linderaJapaneseDependency", "model", model)
                .addTokenFilter(
                    "linderaJapaneseDependencyPair",
                    "form",
                    "word_particle",
                    "compound",
                    "both",
                    "compoundNumber",
                    "drop_leading")
                .build()) {
      for (String line : LinderaTestTokens.lines(dependencies, text)) {
        assertFalse(line, line.endsWith("Optional.empty"));
      }
      assertAnalyzesTo(pairs, text, new String[] {"銀行>支店", "支店>治す", "頭痛>治す", "治す>党", "議席>党"});
      assertAnalyzesTo(changed, text, new String[] {"東西銀行/の>支店", "支店/で>治す", "頭痛/を>治す", "議席/の>党"});
    }
  }

  /** The analyzer is not made with a wrong argument, and the message names it or the filter. */
  public void testWrongArguments() {
    String[][] cases = {
      {"^linderaUnicodeNormalize", "kind nfx", "unicode_normalize"},
      {"^linderaJapaneseIterationMark", "normalizeKana ture", "normalizeKana"},
      {"^linderaJapaneseIterationMark", "normalizeKanji yes", "normalizeKanji"},
      {"linderaJapaneseKatakanaStem", "min 0", "japanese_katakana_stem"},
      {"linderaJapaneseKatakanaStem", "min x", "x"},
      {"linderaJapaneseKana", "", "missing parameter 'kind'"},
      {"linderaJapaneseKana", "kind romaji", "japanese_kana"},
      {"linderaJapaneseKeepTags", "", "missing parameter 'tags'"},
      {"linderaKoreanKeepTags", "", "missing parameter 'tags'"},
      {"linderaJapaneseCompoundWord", "newTag 名詞", "missing parameter 'tags'"},
      {"linderaKoreanCompoundWord", "newTag NR", "missing parameter 'tags'"},
      {"linderaKoreanDecompound", "mode none", "korean_decompound"},
      {"linderaKoreanDecompound", "types compound", "korean_decompound"},
      {"linderaKoreanDecompound", "types Compound,", "korean_decompound"},
      {"linderaJapaneseDependency", "", "missing parameter 'model'"},
      {"linderaJapaneseDependency", "model /no/such/model", "/no/such/model"},
      {"linderaJapaneseDependencyPair", "form x", "japanese_dependency_pair"},
      {"linderaJapaneseDependencyPair", "compound x", "japanese_dependency_pair"},
      {"linderaJapaneseDependencyPair", "compoundNumber x", "japanese_dependency_pair"},
    };
    List<String> wrong = new ArrayList<>();
    for (String[] c : cases) {
      wrong.addAll(notRefused(c[0], c[1], c[2]));
    }
    // An argument that no filter has.
    for (String name : classes().keySet()) {
      if (name.equals("lindera")) {
        continue;
      }
      String required =
          switch (name) {
            case "linderaJapaneseKana" -> "kind hiragana ";
            case "linderaJapaneseDependency" -> "model x ";
            case "linderaJapaneseKeepTags",
                "linderaKoreanKeepTags",
                "linderaJapaneseCompoundWord",
                "linderaKoreanCompoundWord" ->
                "tags x ";
            default -> "";
          };
      boolean charFilter = CharFilterFactory.availableCharFilters().contains(name);
      wrong.addAll(notRefused((charFilter ? "^" : "") + name, required + "bogusArg x", "bogusArg"));
    }
    assertEquals(List.of(), wrong);
  }

  /** What is wrong with the refusal of a factory; empty if there is nothing. */
  private static List<String> notRefused(String name, String args, String message) {
    String title = name + " " + args + ": ";
    try {
      Case c = new Case(name, args, "", "", "");
      if (name.startsWith("^")) {
        CustomAnalyzer.builder().addCharFilter(name.substring(1), c.argArray());
      } else {
        CustomAnalyzer.builder().addTokenFilter(name, c.argArray());
      }
      return List.of(title + "not refused");
    } catch (IllegalArgumentException e) {
      return e.getMessage().contains(message) ? List.of() : List.of(title + e.getMessage());
    } catch (IOException e) {
      return List.of(title + e);
    }
  }

  /** A file that is not there, and a factory that did not get what reads its files. */
  public void testFiles() throws IOException {
    for (String name :
        List.of(
            "linderaJapaneseStopTags",
            "linderaJapaneseKeepTags",
            "linderaJapaneseCompoundWord",
            "linderaJapaneseNumber",
            "linderaKoreanStopTags",
            "linderaKoreanKeepTags",
            "linderaKoreanCompoundWord",
            "linderaKoreanNumber")) {
      IOException missing =
          expectThrows(
              IOException.class,
              () -> CustomAnalyzer.builder(files()).addTokenFilter(name, "tags", "no_such.txt"));
      assertTrue(missing.getMessage(), missing.getMessage().contains("no_such.txt"));

      TokenFilterFactory factory =
          TokenFilterFactory.forName(name, new HashMap<>(Map.of("tags", "numbers_ko.txt")));
      IllegalStateException early =
          expectThrows(IllegalStateException.class, () -> factory.create(null));
      assertTrue(early.getMessage(), early.getMessage().contains("inform"));
      ((AbstractLinderaTagsFilterFactory) factory)
          .inform(new FilesystemResourceLoader(files(), getClass().getClassLoader()));
      factory.create(new org.apache.lucene.tests.analysis.CannedTokenStream()).close();
    }
  }

  /** The number filter changes a joined word only if it takes the part of speech of that word. */
  public void testNumbersOfJoinedWords() throws IOException {
    String[][] cases = {
      {"Korean", "numbers_ko.txt", null, null, "10만 원", "10만"},
      {"Korean", "numbers_ko.txt", "NR", null, "10만 원", "100000"},
      {"Japanese", "numbers_ja.txt", null, null, "一二三円", "123"},
      {"Japanese", "numbers_ja.txt", null, "numbers_ja.txt", "一二三円", "一二三"},
      {"Japanese", "numbers_ja.txt", "名詞,数", "numbers_ja.txt", "一二三円", "123"},
    };
    List<String> wrong = new ArrayList<>();
    for (String[] c : cases) {
      Map<String, String> compound = new HashMap<>(Map.of("tags", c[1]));
      if (c[2] != null) {
        compound.put("newTag", c[2]);
      }
      Map<String, String> number =
          c[3] == null ? new HashMap<>() : new HashMap<>(Map.of("tags", c[3]));
      try (Analyzer analyzer =
          tokenizer(files(), c[0].equals("Korean"))
              .addTokenFilter("lindera" + c[0] + "CompoundWord", compound)
              .addTokenFilter("lindera" + c[0] + "Number", number)
              .build()) {
        String first = LinderaTestTokens.termsAndPositions(analyzer, c[4]).get(0);
        if (!first.equals(c[5] + "@0")) {
          wrong.add(List.of(c[0], String.valueOf(c[2]), String.valueOf(c[3]), first).toString());
        }
      }
    }
    assertEquals(List.of(), wrong);
  }

  /** A list may have spaces after its commas. */
  public void testListsWithSpaces() throws IOException {
    try (Analyzer files =
            tokenizer(files(), false)
                .addTokenFilter(
                    "linderaJapaneseCompoundWord", "tags", "numbers_ja.txt, counters_ja.txt")
                .build();
        Analyzer types =
            tokenizer(files(), true)
                .addTokenFilter("linderaKoreanDecompound", "types", "Preanalysis, Compound")
                .build()) {
      assertAnalyzesTo(files, "一二三円", new String[] {"一二三円"});
      assertAnalyzesTo(types, "서울특별시에서", new String[] {"서울", "특별", "시", "에서"});
    }
  }

  /** A query term that is not tokenized gets the character filters, and no token filter. */
  public void testNormalize() throws IOException {
    try (Analyzer analyzer =
        CustomAnalyzer.builder()
            .addCharFilter("linderaUnicodeNormalize")
            .addCharFilter("linderaJapaneseIterationMark")
            .withTokenizer("lindera", "dictionary", LinderaTestDictionary.path())
            .addTokenFilter("linderaJapaneseKatakanaStem")
            .addTokenFilter("linderaPunctuation")
            .build()) {
      assertEquals(new BytesRef("時時サーバー*"), analyzer.normalize("field", "時々ｻｰﾊﾞｰ＊"));
    }
  }
}
