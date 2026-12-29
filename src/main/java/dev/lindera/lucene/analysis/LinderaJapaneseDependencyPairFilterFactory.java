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

import java.util.HashMap;
import java.util.Map;

/**
 * Makes {@link LinderaTokenFilter}s that replace the words of a Japanese text with its pairs of a
 * word and the word that it depends on, under the SPI name {@value #NAME}.
 *
 * <p>The arguments are:
 *
 * <ul>
 *   <li>{@code form}: {@code word} (the default); or {@code word_particle}, for pairs with the
 *       particle between the two, such as {@code 頭痛/を>治す}, and none for a phrase without a particle
 *   <li>{@code compound}: {@code none} (the default); {@code dependent}, for the whole of a
 *       compound noun, and not its last word only, as the first of a pair; or {@code both}, for the
 *       second too
 *   <li>{@code compoundNumber}: {@code keep} (the default); or {@code drop_leading}, for a compound
 *       noun without the numbers, and their counter, that it begins with
 * </ul>
 *
 * <p>For example, {@code 頭痛を治す} becomes {@code 頭痛>治す}. It comes after {@link
 * LinderaJapaneseDependencyFilterFactory linderaJapaneseDependency}. No word of the text is left,
 * so the pairs are for a field of their own.
 */
public final class LinderaJapaneseDependencyPairFilterFactory
    extends AbstractLinderaTokenFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaJapaneseDependencyPair";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is unknown or wrong
   */
  public LinderaJapaneseDependencyPairFilterFactory(Map<String, String> args) {
    super(args);
    Map<String, String> filterArgs = new HashMap<>();
    putIfGiven(filterArgs, "form", get(args, "form"));
    putIfGiven(filterArgs, "compound", get(args, "compound"));
    putIfGiven(filterArgs, "compound_number", get(args, "compoundNumber"));
    checkAllRead(args);
    makeFilter("japanese_dependency_pair", filterArgs);
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaJapaneseDependencyPairFilterFactory() {
    throw defaultCtorException();
  }

  private static void putIfGiven(Map<String, String> filterArgs, String name, String value) {
    if (value != null) {
      filterArgs.put(name, value);
    }
  }
}
