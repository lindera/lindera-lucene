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
 * Makes {@link LinderaTokenFilter}s that write the Korean words for numbers in Arabic numerals,
 * under the SPI name {@value #NAME}.
 *
 * <p>The argument is:
 *
 * <ul>
 *   <li>{@code tags}: the parts of speech of the words to change, as the names of files in UTF-8,
 *       separated by commas, with one part of speech on each line. A line that starts with {@code
 *       #} is a comment. By default, the words of {@code SN} and {@code NR}
 * </ul>
 *
 * <p>For example, {@code 만} becomes {@code 10000}. ko-dic splits a number into its parts, which
 * {@code linderaKoreanCompoundWord} before this filter joins. Give that one the {@code newTag}
 * {@code NR}: a joined word has a part of speech of its own by default, which this filter does not
 * change.
 *
 * <p>A part of speech is a tag of ko-dic, such as {@code JKS}. An inflected word has the tags of
 * its parts, joined with a plus sign, such as {@code VV+EP}, which is a tag of its own: put {@code
 * linderaKoreanDecompound} before this filter, to split the word into its parts.
 */
public final class LinderaKoreanNumberFilterFactory extends AbstractLinderaTagsFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaKoreanNumber";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is unknown or wrong
   */
  public LinderaKoreanNumberFilterFactory(Map<String, String> args) {
    super(args);
    String tagFiles = get(args, TAGS);
    checkAllRead(args);
    makeFilter("korean_number", tagFiles, Map.of());
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaKoreanNumberFilterFactory() {
    throw defaultCtorException();
  }
}
