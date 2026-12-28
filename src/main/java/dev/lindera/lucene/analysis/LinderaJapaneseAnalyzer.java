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
import dev.lindera.Metadata;
import dev.lindera.Mode;
import dev.lindera.Schema;
import dev.lindera.TokenizerBuilder;
import dev.lindera.UserDictionary;
import dev.lindera.lucene.analysis.tokenattributes.LinderaTokenAttribute;
import java.io.Reader;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.FilteringTokenFilter;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.StopFilter;
import org.apache.lucene.analysis.StopwordAnalyzerBase;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;

/**
 * An analyzer for searching Japanese text with an IPADIC dictionary, comparable to the {@code
 * JapaneseAnalyzer} of Lucene.
 *
 * <p>These steps run in Lindera, in one call for a text:
 *
 * <ol>
 *   <li>{@code unicode_normalize}, with NFKC: full-width letters become half-width ones, and
 *       half-width katakana full-width
 *   <li>the segmentation; by default in the mode {@link Mode#DECOMPOSE}, which splits compound
 *       words
 *   <li>{@code japanese_base_form}: an inflected word becomes its base form
 *   <li>{@code japanese_katakana_stem}: the prolonged sound mark at the end of a katakana word of 4
 *       characters or more is removed
 * </ol>
 *
 * <p>Then these run on the terms: a filter that removes the words of some parts of speech, such as
 * the particles, and the terms that have only punctuation and symbols; a {@link LowerCaseFilter};
 * and, when there are stop words, a {@link StopFilter}. By default no stop words are removed. What
 * is removed leaves a gap in the positions.
 *
 * <p>The analyzer owns a native tokenizer, which {@link #close()} frees. The dictionaries it is
 * made with can be closed as soon as it is made.
 *
 * <p>The environment does not change the analyzer: it does not read the configuration file that the
 * variable {@code LINDERA_CONFIG_FILE} names, as {@link TokenizerBuilder#TokenizerBuilder()} does.
 *
 * <pre>{@code
 * Analyzer analyzer;
 * try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ipadic")) {
 *   analyzer = new LinderaJapaneseAnalyzer(dictionary);
 * }
 * }</pre>
 */
public final class LinderaJapaneseAnalyzer extends StopwordAnalyzerBase {
  /** A katakana word is stemmed when it has more characters than this. */
  private static final int KATAKANA_STEM_MIN = 3;

  /** The parts of speech that the {@code JapaneseAnalyzer} of Lucene removes, as Lindera tags. */
  private static final Set<String> DEFAULT_STOP_TAGS =
      Set.of(
          "接続詞",
          "助詞",
          "助詞,格助詞",
          "助詞,格助詞,一般",
          "助詞,格助詞,引用",
          "助詞,格助詞,連語",
          "助詞,接続助詞",
          "助詞,係助詞",
          "助詞,副助詞",
          "助詞,間投助詞",
          "助詞,並立助詞",
          "助詞,終助詞",
          "助詞,副助詞／並立助詞／終助詞",
          "助詞,連体化",
          "助詞,副詞化",
          "助詞,特殊",
          "助動詞",
          "記号",
          "記号,一般",
          "記号,読点",
          "記号,句点",
          "記号,空白",
          "記号,括弧開",
          "記号,括弧閉",
          "その他,間投",
          "フィラー",
          "非言語音");

  /** The number of the levels of a part of speech. */
  private static final int TAG_LEVELS = 4;

  /** The parts of speech to remove, each with all its levels. */
  private final Set<String> stopTags;

  /** The index of the first level of the part of speech in the details of a word. */
  private final int tagIndex;

  private final CharacterFilter normalizer;
  private final dev.lindera.Tokenizer tokenizer;

  /**
   * Makes an analyzer that splits compound words, removes the {@linkplain #getDefaultStopTags()
   * default parts of speech}, and removes no stop words.
   *
   * @param dictionary the dictionary, an IPADIC one
   * @throws IllegalStateException the dictionary is closed
   */
  public LinderaJapaneseAnalyzer(Dictionary dictionary) {
    this(dictionary, null, Mode.DECOMPOSE, DEFAULT_STOP_TAGS, CharArraySet.EMPTY_SET);
  }

  /**
   * Makes an analyzer.
   *
   * @param dictionary the dictionary; an IPADIC one, or one that the stop tags are for
   * @param userDictionary the words to add to the dictionary, or {@code null} for none
   * @param mode the mode of the segmentation
   * @param stopTags the parts of speech to remove, as the tags of {@code japanese_stop_tags} of
   *     Lindera: up to 4 levels, joined with commas, that are the whole part of speech of a word
   * @param stopWords the terms to remove, compared with the terms of the index: in base form, in
   *     lower case, and with no prolonged sound mark at the end
   * @throws IllegalStateException a dictionary is closed
   */
  public LinderaJapaneseAnalyzer(
      Dictionary dictionary,
      UserDictionary userDictionary,
      Mode mode,
      Set<String> stopTags,
      CharArraySet stopWords) {
    super(Objects.requireNonNull(stopWords, "stopWords"));
    Objects.requireNonNull(dictionary, "dictionary");
    Objects.requireNonNull(mode, "mode");
    this.stopTags = new HashSet<>();
    for (String tag : stopTags) {
      this.stopTags.add(withAllLevels(tag));
    }
    this.tagIndex = tagIndex(dictionary);
    this.normalizer = CharacterFilter.create("unicode_normalize", Map.of("kind", "nfkc"));
    // An empty configuration, as new TokenizerBuilder() reads the one that the environment names.
    try (TokenizerBuilder builder = TokenizerBuilder.fromConfig(Map.of())) {
      builder.setDictionary(dictionary).setMode(mode).appendCharacterFilter(normalizer);
      if (userDictionary != null) {
        builder.setUserDictionary(userDictionary);
      }
      this.tokenizer =
          builder
              .appendTokenFilter("japanese_base_form")
              .appendTokenFilter("japanese_katakana_stem", Map.of("min", KATAKANA_STEM_MIN))
              .build();
    } catch (RuntimeException e) {
      normalizer.close();
      throw e;
    }
  }

  /**
   * The parts of speech that are removed by default: the particles, the auxiliary verbs, the
   * conjunctions, the symbols and the fillers of IPADIC, which are those that the {@code
   * JapaneseAnalyzer} of Lucene removes.
   *
   * @return the tags, in a set that cannot be changed
   */
  public static Set<String> getDefaultStopTags() {
    return DEFAULT_STOP_TAGS;
  }

  @Override
  protected TokenStreamComponents createComponents(String fieldName) {
    LinderaTokenizer source = new LinderaTokenizer(tokenizer);
    TokenStream result = new LowerCaseFilter(new StopTagFilter(source));
    if (!stopwords.isEmpty()) {
      result = new StopFilter(result, stopwords);
    }
    return new TokenStreamComponents(source, result);
  }

  @Override
  protected Reader initReaderForNormalization(String fieldName, Reader reader) {
    return new LinderaCharFilter(reader, normalizer);
  }

  @Override
  protected TokenStream normalize(String fieldName, TokenStream in) {
    return new LowerCaseFilter(in);
  }

  /** A tag with the levels that it does not have as {@code *}, as the dictionaries write them. */
  private static String withAllLevels(String tag) {
    String[] levels = Arrays.copyOf(tag.split(",", -1), TAG_LEVELS);
    for (int i = 0; i < TAG_LEVELS; i++) {
      if (levels[i] == null) {
        levels[i] = "*";
      }
    }
    return String.join(",", levels);
  }

  /** Where the part of speech is in the details of the words of a dictionary. */
  private static int tagIndex(Dictionary dictionary) {
    try (Metadata metadata = dictionary.metadata();
        Schema schema = metadata.dictionarySchema()) {
      return Math.max(0, schema.customFields().indexOf("part_of_speech"));
    }
  }

  /**
   * Removes the words of the stop tags, and the terms that are only punctuation and symbols. NFKC
   * makes marks such as {@code （} half-width, which IPADIC does not have, so they are unknown words
   * and not symbols by their part of speech.
   *
   * <p>It does the work of {@code japanese_stop_tags}, which could run in the pipeline of Lindera,
   * but could then not tell {@link #end()} how many tokens it removed at the end of the text.
   */
  private final class StopTagFilter extends FilteringTokenFilter {
    private final CharTermAttribute termAtt = addAttribute(CharTermAttribute.class);
    private final LinderaTokenAttribute linderaAtt = addAttribute(LinderaTokenAttribute.class);

    StopTagFilter(TokenStream input) {
      super(input);
    }

    @Override
    protected boolean accept() {
      List<String> details = linderaAtt.getDetails();
      int from = Math.min(tagIndex, details.size());
      int to = Math.min(from + TAG_LEVELS, details.size());
      return !stopTags.contains(String.join(",", details.subList(from, to))) && !isPunctuation();
    }

    private boolean isPunctuation() {
      for (int i = 0; i < termAtt.length(); i++) {
        if (!LinderaJapaneseAnalyzer.isPunctuation(termAtt.charAt(i))) {
          return false;
        }
      }
      return true;
    }
  }

  /** Whether the tokenizer of the {@code JapaneseAnalyzer} of Lucene discards the character. */
  private static boolean isPunctuation(char c) {
    return switch (Character.getType(c)) {
      case Character.SPACE_SEPARATOR,
          Character.LINE_SEPARATOR,
          Character.PARAGRAPH_SEPARATOR,
          Character.CONTROL,
          Character.FORMAT,
          Character.DASH_PUNCTUATION,
          Character.START_PUNCTUATION,
          Character.END_PUNCTUATION,
          Character.CONNECTOR_PUNCTUATION,
          Character.OTHER_PUNCTUATION,
          Character.MATH_SYMBOL,
          Character.CURRENCY_SYMBOL,
          Character.MODIFIER_SYMBOL,
          Character.OTHER_SYMBOL,
          Character.INITIAL_QUOTE_PUNCTUATION,
          Character.FINAL_QUOTE_PUNCTUATION ->
          true;
      default -> false;
    };
  }

  /** Closes the analyzer, and frees its native tokenizer. */
  @Override
  public void close() {
    super.close();
    tokenizer.close();
    normalizer.close();
  }
}
