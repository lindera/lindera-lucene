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
 * Makes {@link LinderaTokenFilter}s that remove the prolonged sound mark at the end of a katakana
 * word, under the SPI name {@value #NAME}.
 *
 * <p>The argument is:
 *
 * <ul>
 *   <li>{@code min}: a word is changed when it has more characters than this; {@code 3} by default
 * </ul>
 *
 * <p>For example, {@code サーバー} becomes {@code サーバ}, and {@code コピー}, with 3 characters, stays as it
 * is.
 */
public final class LinderaJapaneseKatakanaStemFilterFactory
    extends AbstractLinderaTokenFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaJapaneseKatakanaStem";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is unknown or wrong
   */
  public LinderaJapaneseKatakanaStemFilterFactory(Map<String, String> args) {
    super(args);
    int min = getInt(args, "min", LinderaDefaults.KATAKANA_STEM_MIN);
    checkAllRead(args);
    makeFilter("japanese_katakana_stem", Map.of("min", min));
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaJapaneseKatakanaStemFilterFactory() {
    throw defaultCtorException();
  }
}
