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
 * Makes {@link LinderaTokenFilter}s that write the kana of a word in hiragana or in katakana, under
 * the SPI name {@value #NAME}.
 *
 * <p>The argument is:
 *
 * <ul>
 *   <li>{@code kind} (required): {@code hiragana} or {@code katakana}
 * </ul>
 */
public final class LinderaJapaneseKanaFilterFactory extends AbstractLinderaTokenFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaJapaneseKana";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is missing, unknown or wrong
   */
  public LinderaJapaneseKanaFilterFactory(Map<String, String> args) {
    super(args);
    String kind = require(args, "kind");
    checkAllRead(args);
    makeFilter("japanese_kana", Map.of("kind", kind));
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaJapaneseKanaFilterFactory() {
    throw defaultCtorException();
  }
}
