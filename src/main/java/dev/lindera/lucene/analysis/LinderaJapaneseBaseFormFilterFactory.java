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
 * Makes {@link LinderaTokenFilter}s that replace an inflected Japanese word with its base form,
 * under the SPI name {@value #NAME}.
 *
 * <p>It has no arguments.
 *
 * <p>For example, {@code 飲ん} becomes {@code 飲む}. A word that is not in the dictionary stays as it
 * is.
 */
public final class LinderaJapaneseBaseFormFilterFactory extends AbstractLinderaTokenFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaJapaneseBaseForm";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException there is an argument
   */
  public LinderaJapaneseBaseFormFilterFactory(Map<String, String> args) {
    super(args);
    checkAllRead(args);
    makeFilter("japanese_base_form", Map.of());
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaJapaneseBaseFormFilterFactory() {
    throw defaultCtorException();
  }
}
