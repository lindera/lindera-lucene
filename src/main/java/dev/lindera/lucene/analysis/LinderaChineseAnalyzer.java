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
import java.util.List;
import java.util.Map;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.StopFilter;

/**
 * An analyzer for searching Chinese text with a dictionary for Chinese, such as CC-CEDICT,
 * comparable to the {@code SmartChineseAnalyzer} of Lucene.
 *
 * <p>These steps run in Lindera, in one call for a text:
 *
 * <ol>
 *   <li>{@code unicode_normalize}, with NFKC: full-width letters become half-width ones
 *   <li>the segmentation
 * </ol>
 *
 * <p>Then these run on the terms: a {@link LinderaPunctuationFilter}; a {@link LowerCaseFilter};
 * and, when there are stop words, a {@link StopFilter}. By default no stop words are removed. What
 * is removed leaves a gap in the positions.
 *
 * <p>Traditional and simplified characters stay as they are: a word in the ones does not find the
 * word in the others.
 *
 * <p>The analyzer owns a native tokenizer, which {@link #close()} frees. The dictionaries it is
 * made with can be closed as soon as it is made.
 *
 * <p>The environment does not change the analyzer: it does not read the configuration file that the
 * variable {@code LINDERA_CONFIG_FILE} names, as {@link TokenizerBuilder#TokenizerBuilder()} does.
 *
 * <pre>{@code
 * Analyzer analyzer;
 * try (Dictionary dictionary = Dictionary.load("/path/to/lindera-cc-cedict")) {
 *   analyzer = new LinderaChineseAnalyzer(dictionary);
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
 *         .withTokenizer("lindera", "dictionary", "/path/to/lindera-cc-cedict")
 *         .addTokenFilter("linderaPunctuation")
 *         .addTokenFilter("lowercase")
 *         .build();
 * }</pre>
 */
public final class LinderaChineseAnalyzer extends AbstractLinderaAnalyzer {
  /**
   * Makes an analyzer that keeps the words of the dictionary whole, and removes no stop words.
   *
   * @param dictionary the dictionary, such as a CC-CEDICT or a Jieba one
   * @throws IllegalStateException the dictionary is closed
   */
  public LinderaChineseAnalyzer(Dictionary dictionary) {
    this(dictionary, null, Mode.NORMAL, CharArraySet.EMPTY_SET);
  }

  /**
   * Makes an analyzer.
   *
   * @param dictionary the dictionary, such as a CC-CEDICT or a Jieba one
   * @param userDictionary the words to add to the dictionary, or {@code null} for none
   * @param mode the mode of the segmentation; {@link Mode#DECOMPOSE} splits long words
   * @param stopWords the terms to remove, compared with the terms of the index: in lower case
   * @throws IllegalStateException a dictionary is closed
   */
  public LinderaChineseAnalyzer(
      Dictionary dictionary, UserDictionary userDictionary, Mode mode, CharArraySet stopWords) {
    super(
        dictionary,
        userDictionary,
        mode,
        StopTags.NONE,
        stopWords,
        () ->
            List.of(
                CharacterFilter.create(
                    "unicode_normalize", Map.of("kind", LinderaDefaults.NORMALIZATION))),
        builder -> {});
  }
}
