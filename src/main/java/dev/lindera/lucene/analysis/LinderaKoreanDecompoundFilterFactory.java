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

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Makes {@link LinderaTokenFilter}s that split the compound and the inflected words of Korean into
 * their parts, with ko-dic, under the SPI name {@value #NAME}.
 *
 * <p>The arguments are:
 *
 * <ul>
 *   <li>{@code mode}: {@code discard} (the default), for the parts only, or {@code mixed}, for the
 *       word and its parts at the same place
 *   <li>{@code types}: the types of the words to split, separated by commas: {@code Compound},
 *       {@code Inflect} and {@code Preanalysis}; by default all three
 * </ul>
 *
 * <p>For example, {@code 서울특별시} becomes {@code 서울}, {@code 특별} and {@code 시}.
 */
public final class LinderaKoreanDecompoundFilterFactory extends AbstractLinderaTokenFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaKoreanDecompound";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is unknown or wrong
   */
  public LinderaKoreanDecompoundFilterFactory(Map<String, String> args) {
    super(args);
    Map<String, Object> filterArgs = new HashMap<>();
    filterArgs.put("mode", get(args, "mode", "discard"));
    String types = get(args, "types");
    if (types != null) {
      filterArgs.put("types", Arrays.stream(types.split(",", -1)).map(String::trim).toList());
    }
    checkAllRead(args);
    makeFilter("korean_decompound", filterArgs);
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaKoreanDecompoundFilterFactory() {
    throw defaultCtorException();
  }
}
