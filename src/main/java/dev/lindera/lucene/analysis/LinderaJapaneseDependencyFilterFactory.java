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
 * Makes {@link LinderaTokenFilter}s that find which phrase of a Japanese text depends on which,
 * under the SPI name {@value #NAME}.
 *
 * <p>The argument is:
 *
 * <ul>
 *   <li>{@code model} (required): the path of a model of Lindera for the dictionary of the
 *       tokenizer, such as {@code dependency.model} of the archive {@code
 *       lindera-dependency-ipadic} of its releases
 * </ul>
 *
 * <p>It changes no term: it adds what it found to the tokens, for {@link
 * LinderaJapaneseDependencyPairFilterFactory linderaJapaneseDependencyPair}. It comes before any
 * filter that removes, joins or changes tokens.
 */
public final class LinderaJapaneseDependencyFilterFactory
    extends AbstractLinderaTokenFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaJapaneseDependency";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is missing, unknown or wrong
   */
  public LinderaJapaneseDependencyFilterFactory(Map<String, String> args) {
    super(args);
    String model = require(args, "model");
    checkAllRead(args);
    makeFilter("japanese_dependency", Map.of("model", model));
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaJapaneseDependencyFilterFactory() {
    throw defaultCtorException();
  }
}
