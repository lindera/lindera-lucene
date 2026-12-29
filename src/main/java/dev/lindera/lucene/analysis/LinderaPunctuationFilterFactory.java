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
import org.apache.lucene.analysis.TokenFilterFactory;
import org.apache.lucene.analysis.TokenStream;

/**
 * Makes {@link LinderaPunctuationFilter}s, which remove the terms that have only punctuation,
 * symbols and spaces, under the SPI name {@value #NAME}.
 *
 * <p>It has no arguments.
 */
public final class LinderaPunctuationFilterFactory extends TokenFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "linderaPunctuation";

  /**
   * Makes a factory from its arguments.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException there is an argument
   */
  public LinderaPunctuationFilterFactory(Map<String, String> args) {
    super(args);
    if (!args.isEmpty()) {
      throw new IllegalArgumentException("Unknown parameters: " + args);
    }
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaPunctuationFilterFactory() {
    throw defaultCtorException();
  }

  @Override
  public LinderaPunctuationFilter create(TokenStream input) {
    return new LinderaPunctuationFilter(input);
  }
}
