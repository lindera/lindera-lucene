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
 * Makes {@link LinderaCharFilter}s that replace the iteration marks of Japanese with the characters
 * that they repeat, under the SPI name {@value #NAME}.
 *
 * <p>The arguments are:
 *
 * <ul>
 *   <li>{@code normalizeKanji}: whether to replace the mark for kanji, {@code 々}; {@code true} (the
 *       default) or {@code false}
 *   <li>{@code normalizeKana}: whether to replace the marks for kana, {@code ゝ}, {@code ゞ}, {@code
 *       ヽ} and {@code ヾ}; {@code true} (the default) or {@code false}
 * </ul>
 *
 * <p>For example, {@code 時々} becomes {@code 時時}, and {@code こゝろ} becomes {@code こころ}.
 */
public final class LinderaJapaneseIterationMarkCharFilterFactory
    extends AbstractLinderaCharFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaJapaneseIterationMark";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is unknown or wrong
   */
  public LinderaJapaneseIterationMarkCharFilterFactory(Map<String, String> args) {
    super(args);
    boolean kanji = getTrueOrFalse(args, "normalizeKanji");
    boolean kana = getTrueOrFalse(args, "normalizeKana");
    checkAllRead(args);
    makeFilter("japanese_iteration_mark", Map.of("normalize_kanji", kanji, "normalize_kana", kana));
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaJapaneseIterationMarkCharFilterFactory() {
    throw defaultCtorException();
  }
}
