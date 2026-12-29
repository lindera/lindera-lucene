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

import dev.lindera.CharacterFilter;
import dev.lindera.LinderaException;
import java.io.Reader;
import java.util.List;
import java.util.Map;
import org.apache.lucene.analysis.CharFilterFactory;

/**
 * A factory of {@link LinderaCharFilter}s. It makes one Lindera filter, or several that run one
 * after the other, which all the character filters it creates share.
 */
abstract class AbstractLinderaCharFilterFactory extends CharFilterFactory {
  private List<CharacterFilter> filters;

  /** For the default constructor of a factory, which cannot make one. */
  AbstractLinderaCharFilterFactory() {}

  /**
   * Starts to read the arguments. The constructor of the factory reads its own, and then makes the
   * filter.
   */
  AbstractLinderaCharFilterFactory(Map<String, String> args) {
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
      useFilters(List.of(CharacterFilter.create(kind, filterArgs)));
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
      useFilters(
          List.of(
              json == null ? CharacterFilter.create(kind) : CharacterFilter.create(kind, json)));
    } catch (LinderaException e) {
      throw cannotMake(kind, e);
    }
  }

  /**
   * Takes Lindera filters that are made.
   *
   * @param filters the filters, at least one, in their order
   */
  final void useFilters(List<CharacterFilter> filters) {
    this.filters = filters;
  }

  private static IllegalArgumentException cannotMake(String kind, LinderaException cause) {
    return new IllegalArgumentException(
        "Cannot make the character filter " + kind + ": " + cause.getMessage(), cause);
  }

  /**
   * Reads an argument that is {@code true} or {@code false}, and {@code true} by default. {@code
   * getBoolean} of Lucene takes any other value as {@code false}, also a misspelled one.
   */
  final boolean getTrueOrFalse(Map<String, String> args, String name) {
    return Boolean.parseBoolean(get(args, name, List.of("true", "false"), "true"));
  }

  /** Fails if the factory did not read all its arguments. */
  static void checkAllRead(Map<String, String> args) {
    if (!args.isEmpty()) {
      throw new IllegalArgumentException("Unknown parameters: " + args);
    }
  }

  @Override
  public LinderaCharFilter create(Reader input) {
    return LinderaCharFilter.chain(input, filters);
  }

  /** Filters the text of a query term that is not tokenized, such as a wildcard, as well. */
  @Override
  public Reader normalize(Reader input) {
    return create(input);
  }
}
