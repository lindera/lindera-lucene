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
import dev.lindera.UserDictionary;
import java.util.Set;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.StopFilter;

/**
 * An analyzer for searching Korean text with a ko-dic dictionary, comparable to the {@code
 * KoreanAnalyzer} of Lucene.
 *
 * <p>These steps run in Lindera, in one call for a text:
 *
 * <ol>
 *   <li>the normalization of {@link LinderaKoreanNormalizeCharFilterFactory}: full-width letters
 *       become half-width ones, and ㆍ the middle dot
 *   <li>the segmentation
 *   <li>{@code korean_decompound}: a compound or an inflected word becomes its parts
 *   <li>{@code korean_reading_form}: a word in Hanja becomes its reading in Hangul
 * </ol>
 *
 * <p>Then these run on the terms: a filter that removes the words of some parts of speech, such as
 * the particles and the endings; a {@link LinderaPunctuationFilter}; a {@link LowerCaseFilter};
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
 * try (Dictionary dictionary = Dictionary.load("/path/to/lindera-ko-dic")) {
 *   analyzer = new LinderaKoreanAnalyzer(dictionary);
 * }
 * }</pre>
 *
 * <p>A {@link org.apache.lucene.analysis.custom.CustomAnalyzer} with the same steps, to change one
 * of them, gives the same terms:
 *
 * <pre>{@code
 * Analyzer analyzer =
 *     CustomAnalyzer.builder()
 *         .addCharFilter("linderaKoreanNormalize")
 *         .withTokenizer("lindera", "dictionary", "/path/to/lindera-ko-dic")
 *         .addTokenFilter("linderaKoreanDecompound")
 *         .addTokenFilter("linderaKoreanReadingForm")
 *         .addTokenFilter("linderaKoreanStopTags")
 *         .addTokenFilter("linderaPunctuation")
 *         .addTokenFilter("lowercase")
 *         .build();
 * }</pre>
 */
public final class LinderaKoreanAnalyzer extends AbstractLinderaAnalyzer {
  /**
   * Makes an analyzer that removes the {@linkplain #getDefaultStopTags() default parts of speech},
   * and removes no stop words.
   *
   * @param dictionary the dictionary, a ko-dic one
   * @throws IllegalStateException the dictionary is closed
   */
  public LinderaKoreanAnalyzer(Dictionary dictionary) {
    this(dictionary, null, LinderaDefaults.KOREAN_STOP_TAGS, CharArraySet.EMPTY_SET);
  }

  /**
   * Makes an analyzer.
   *
   * @param dictionary the dictionary, a ko-dic one
   * @param userDictionary the words to add to the dictionary, or {@code null} for none
   * @param stopTags the parts of speech to remove, as the tags of {@code korean_stop_tags} of
   *     Lindera, such as {@code JKB}. They are compared with the parts of a compound or an
   *     inflected word, and not with the word
   * @param stopWords the terms to remove, compared with the terms of the index: the parts of a
   *     word, in Hangul, and in lower case
   * @throws IllegalStateException a dictionary is closed
   */
  public LinderaKoreanAnalyzer(
      Dictionary dictionary,
      UserDictionary userDictionary,
      Set<String> stopTags,
      CharArraySet stopWords) {
    super(
        dictionary,
        userDictionary,
        // The other mode is for Japanese: korean_decompound splits the compound words.
        Mode.NORMAL,
        StopTags.of(stopTags, dictionary, "part_of_speech_tag", 1),
        stopWords,
        KoreanNormalization::createFilters,
        builder ->
            builder
                .appendTokenFilter("korean_decompound")
                .appendTokenFilter("korean_reading_form"));
  }

  /**
   * The parts of speech that are removed by default: the particles, the endings, the affixes, the
   * adverbs, the determiners, the interjections and the marks of ko-dic, which are those that the
   * {@code KoreanAnalyzer} of Lucene removes.
   *
   * @return the tags, in a set that cannot be changed
   */
  public static Set<String> getDefaultStopTags() {
    return LinderaDefaults.KOREAN_STOP_TAGS;
  }
}
