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
 * Makes {@link LinderaCharFilter}s that make a text one of the normalization forms of Unicode,
 * under the SPI name {@value #NAME}.
 *
 * <p>The argument is:
 *
 * <ul>
 *   <li>{@code kind}: the form, {@code nfc}, {@code nfd}, {@code nfkc} (the default) or {@code
 *       nfkd}
 * </ul>
 *
 * <p>NFKC, the default, makes full-width letters half-width, and half-width katakana full-width.
 */
public final class LinderaUnicodeNormalizeCharFilterFactory
    extends AbstractLinderaCharFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaUnicodeNormalize";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is unknown or wrong
   */
  public LinderaUnicodeNormalizeCharFilterFactory(Map<String, String> args) {
    super(args);
    String kind = get(args, "kind", LinderaDefaults.NORMALIZATION);
    checkAllRead(args);
    makeFilter("unicode_normalize", Map.of("kind", kind));
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaUnicodeNormalizeCharFilterFactory() {
    throw defaultCtorException();
  }
}
