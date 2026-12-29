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

import dev.lindera.LinderaException;
import java.util.Map;
import org.apache.lucene.analysis.TokenFilterFactory;
import org.apache.lucene.analysis.TokenStream;

/**
 * A factory of {@link LinderaTokenFilter}s. It makes one Lindera filter, which all the token
 * filters it creates share.
 */
abstract class AbstractLinderaTokenFilterFactory extends TokenFilterFactory {
  /** Null until the filter is made: for a filter that reads files, when it has read them. */
  private dev.lindera.TokenFilter filter;

  /** For the default constructor of a factory, which cannot make one. */
  AbstractLinderaTokenFilterFactory() {}

  /**
   * Starts to read the arguments. The constructor of the factory reads its own, and then makes the
   * filter.
   */
  AbstractLinderaTokenFilterFactory(Map<String, String> args) {
    super(args);
  }

  /**
   * Makes the Lindera filter.
   *
   * @param kind the name of the filter in Lindera
   * @param filterArgs the arguments of the filter, with the names they have in Lindera
   * @throws IllegalArgumentException Lindera does not accept the arguments
   */
  final void makeFilter(String kind, Map<String, ?> filterArgs) {
    try {
      filter = dev.lindera.TokenFilter.create(kind, filterArgs);
    } catch (LinderaException e) {
      throw cannotMake(kind, e);
    }
  }

  /**
   * Makes the Lindera filter.
   *
   * @param kind the name of the filter in Lindera
   * @param json the arguments of the filter as a JSON object, or {@code null} for none
   * @throws IllegalArgumentException Lindera does not have the filter, or does not accept the
   *     arguments
   */
  final void makeFilter(String kind, String json) {
    try {
      filter =
          json == null
              ? dev.lindera.TokenFilter.create(kind)
              : dev.lindera.TokenFilter.create(kind, json);
    } catch (LinderaException e) {
      throw cannotMake(kind, e);
    }
  }

  private static IllegalArgumentException cannotMake(String kind, LinderaException cause) {
    return new IllegalArgumentException(
        "Cannot make the token filter " + kind + ": " + cause.getMessage(), cause);
  }

  /** Fails if the factory did not read all its arguments. */
  static void checkAllRead(Map<String, String> args) {
    if (!args.isEmpty()) {
      throw new IllegalArgumentException("Unknown parameters: " + args);
    }
  }

  /**
   * {@inheritDoc}
   *
   * @throws IllegalStateException the factory has not read its files yet
   */
  @Override
  public LinderaTokenFilter create(TokenStream input) {
    if (filter == null) {
      throw new IllegalStateException(
          "The factory has not read its files: call inform(ResourceLoader) before create");
    }
    return new LinderaTokenFilter(input, filter);
  }
}
