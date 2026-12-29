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

import java.util.Map;

/**
 * Makes {@link LinderaTokenFilter}s that write the Japanese words for numbers in Arabic numerals,
 * under the SPI name {@value #NAME}.
 *
 * <p>The argument is:
 *
 * <ul>
 *   <li>{@code tags}: the parts of speech of the words to change, as the names of files in UTF-8,
 *       separated by commas, with one part of speech on each line. A line that starts with {@code
 *       #} is a comment. By default, the words of any part of speech
 * </ul>
 *
 * <p>For example, {@code 十} becomes {@code 10}. A word that has another character too, such as
 * {@code 一部}, stays as it is. IPADIC splits a number such as {@code 一二三} into its digits, which
 * {@code linderaJapaneseCompoundWord} before this filter joins. With {@code tags} here, they need
 * the part of speech of the joined word, the {@code newTag} of that filter.
 *
 * <p>A part of speech is written as in {@code japanese_stop_tags} of Lindera: up to 4 levels,
 * joined with commas, that are the whole part of speech of a word, such as {@code 助詞,格助詞,一般}. The
 * files for the {@code japanesePartOfSpeechStop} filter of Lucene have hyphens in place of the
 * commas, which match no word.
 */
public final class LinderaJapaneseNumberFilterFactory extends AbstractLinderaTagsFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaJapaneseNumber";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is unknown or wrong
   */
  public LinderaJapaneseNumberFilterFactory(Map<String, String> args) {
    super(args);
    String tagFiles = get(args, TAGS);
    checkAllRead(args);
    makeFilter("japanese_number", tagFiles, Map.of());
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaJapaneseNumberFilterFactory() {
    throw defaultCtorException();
  }
}
