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
 * Makes {@link LinderaTokenFilter}s that join the Korean words of some parts of speech that follow
 * each other into one, under the SPI name {@value #NAME}.
 *
 * <p>The arguments are:
 *
 * <ul>
 *   <li>{@code tags} (required): the names of files in UTF-8, separated by commas, with one part of
 *       speech on each line. A line that starts with {@code #} is a comment
 *   <li>{@code newTag}: the part of speech of the joined word; by default {@code 복합어}
 * </ul>
 *
 * <p>A part of speech is a tag of ko-dic, such as {@code JKS}. An inflected word has the tags of
 * its parts, joined with a plus sign, such as {@code VV+EP}, which is a tag of its own: put {@code
 * linderaKoreanDecompound} before this filter, to split the word into its parts.
 */
public final class LinderaKoreanCompoundWordFilterFactory extends AbstractLinderaTagsFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaKoreanCompoundWord";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is missing, unknown or wrong
   */
  public LinderaKoreanCompoundWordFilterFactory(Map<String, String> args) {
    super(args);
    String tagFiles = require(args, TAGS);
    String newTag = get(args, "newTag");
    checkAllRead(args);
    makeFilter(
        "korean_compound_word", tagFiles, newTag == null ? Map.of() : Map.of("new_tag", newTag));
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaKoreanCompoundWordFilterFactory() {
    throw defaultCtorException();
  }
}
