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
import dev.lindera.Mode;
import dev.lindera.TokenizerBuilder;
import dev.lindera.UserDictionary;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.StopFilter;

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
 * the particles; a {@link LinderaPunctuationFilter}; a {@link LowerCaseFilter}; and, when there are
 * stop words, a {@link StopFilter}. By default no stop words are removed. What is removed leaves a
 * gap in the positions.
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
 *
 * <p>A {@link org.apache.lucene.analysis.custom.CustomAnalyzer} with the same steps, to change one
 * of them, gives the same terms:
 *
 * <pre>{@code
 * Analyzer analyzer =
 *     CustomAnalyzer.builder()
 *         .addCharFilter("linderaUnicodeNormalize")
 *         .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic", "mode", "decompose")
 *         .addTokenFilter("linderaJapaneseBaseForm")
 *         .addTokenFilter("linderaJapaneseStopTags")
 *         .addTokenFilter("linderaPunctuation")
 *         .addTokenFilter("linderaJapaneseKatakanaStem")
 *         .addTokenFilter("lowercase")
 *         .build();
 * }</pre>
 */
public final class LinderaJapaneseAnalyzer extends AbstractLinderaAnalyzer {
  /** The number of the levels of a part of speech. */
  private static final int TAG_LEVELS = 4;

  /**
   * Makes an analyzer that splits compound words, removes the {@linkplain #getDefaultStopTags()
   * default parts of speech}, and removes no stop words.
   *
   * @param dictionary the dictionary, an IPADIC one
   * @throws IllegalStateException the dictionary is closed
   */
  public LinderaJapaneseAnalyzer(Dictionary dictionary) {
    this(
        dictionary,
        null,
        Mode.DECOMPOSE,
        LinderaDefaults.JAPANESE_STOP_TAGS,
        CharArraySet.EMPTY_SET);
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
    super(
        dictionary,
        userDictionary,
        mode,
        StopTags.of(withAllLevels(stopTags), dictionary, "part_of_speech", TAG_LEVELS),
        stopWords,
        () ->
            List.of(
                CharacterFilter.create(
                    "unicode_normalize", Map.of("kind", LinderaDefaults.NORMALIZATION))),
        builder ->
            builder
                .appendTokenFilter("japanese_base_form")
                .appendTokenFilter(
                    "japanese_katakana_stem", Map.of("min", LinderaDefaults.KATAKANA_STEM_MIN)));
  }

  /**
   * The parts of speech that are removed by default: the particles, the auxiliary verbs, the
   * conjunctions, the symbols and the fillers of IPADIC, which are those that the {@code
   * JapaneseAnalyzer} of Lucene removes.
   *
   * @return the tags, in a set that cannot be changed
   */
  public static Set<String> getDefaultStopTags() {
    return LinderaDefaults.JAPANESE_STOP_TAGS;
  }

  /**
   * The tags with the levels that they do not have as {@code *}, as the dictionaries write them.
   */
  private static Set<String> withAllLevels(Set<String> tags) {
    return tags.stream()
        .map(LinderaJapaneseAnalyzer::withAllLevels)
        .collect(Collectors.toUnmodifiableSet());
  }

  private static String withAllLevels(String tag) {
    String[] levels = Arrays.copyOf(tag.split(",", -1), TAG_LEVELS);
    for (int i = 0; i < TAG_LEVELS; i++) {
      if (levels[i] == null) {
        levels[i] = "*";
      }
    }
    return String.join(",", levels);
  }
}
