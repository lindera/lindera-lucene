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
 * Makes {@link LinderaCharFilter}s that normalize Korean text, under the SPI name {@value #NAME}.
 * It has no arguments.
 *
 * <p>It is NFKC, but for the letters of Hangul that stand alone:
 *
 * <ul>
 *   <li>Full-width letters become half-width ones, a symbol such as ㎞ the letters km, and the
 *       letters of a decomposed syllable one character, as with {@code linderaUnicodeNormalize}
 *   <li>A letter such as ㅋ stays as it is, as ko-dic has words with it. NFKC makes it another
 *       character, and ㅋㅋㅋ an unknown word. The half-width form of the letter becomes the letter
 *   <li>ㆍ (U+318D), which is written between words, becomes the middle dot, and the filler
 *       (U+3164), which looks like a blank, a space. They are then no part of the word after them
 * </ul>
 */
public final class LinderaKoreanNormalizeCharFilterFactory
    extends AbstractLinderaCharFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaKoreanNormalize";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, of which there are none
   * @throws IllegalArgumentException there is an argument
   */
  public LinderaKoreanNormalizeCharFilterFactory(Map<String, String> args) {
    super(args);
    checkAllRead(args);
    useFilters(KoreanNormalization.createFilters());
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaKoreanNormalizeCharFilterFactory() {
    throw defaultCtorException();
  }
}
