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
 * Makes {@link LinderaTokenFilter}s that join the Japanese words of some parts of speech that
 * follow each other into one, under the SPI name {@value #NAME}.
 *
 * <p>The arguments are:
 *
 * <ul>
 *   <li>{@code tags} (required): the names of files in UTF-8, separated by commas, with one part of
 *       speech on each line. A line that starts with {@code #} is a comment
 *   <li>{@code newTag}: the part of speech of the joined word; by default {@code 複合語}
 * </ul>
 *
 * <p>A part of speech is written as in {@code japanese_stop_tags} of Lindera: up to 4 levels,
 * joined with commas, that are the whole part of speech of a word, such as {@code 助詞,格助詞,一般}. The
 * files for the {@code japanesePartOfSpeechStop} filter of Lucene have hyphens in place of the
 * commas, which match no word.
 */
public final class LinderaJapaneseCompoundWordFilterFactory
    extends AbstractLinderaTagsFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaJapaneseCompoundWord";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is missing, unknown or wrong
   */
  public LinderaJapaneseCompoundWordFilterFactory(Map<String, String> args) {
    super(args);
    String tagFiles = require(args, TAGS);
    String newTag = get(args, "newTag");
    checkAllRead(args);
    makeFilter(
        "japanese_compound_word", tagFiles, newTag == null ? Map.of() : Map.of("new_tag", newTag));
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaJapaneseCompoundWordFilterFactory() {
    throw defaultCtorException();
  }
}
