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
import java.util.Map;
import org.apache.lucene.analysis.CharFilterFactory;

/**
 * Makes {@link LinderaCharFilter}s, under the SPI name {@value #NAME}.
 *
 * <p>The arguments are:
 *
 * <ul>
 *   <li>{@code kind} (required): the name of a character filter of Lindera, such as {@code
 *       unicode_normalize}
 *   <li>{@code args}: the arguments of that filter, as a JSON object; required when the filter
 *       needs some
 * </ul>
 *
 * <p>For example, with {@link org.apache.lucene.analysis.custom.CustomAnalyzer}:
 *
 * <pre>{@code
 * String nfkc =
 *     """
 *     {"kind": "nfkc"}
 *     """;
 * Analyzer analyzer =
 *     CustomAnalyzer.builder()
 *         .addCharFilter("lindera", "kind", "unicode_normalize", "args", nfkc)
 *         .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
 *         .build();
 * }</pre>
 *
 * <p>The factory makes one Lindera filter, which all the character filters it creates share. Its
 * native memory is freed when the factory and its character filters are no longer reachable.
 */
public final class LinderaCharFilterFactory extends CharFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "lindera";

  /** The argument that names the filter. */
  public static final String KIND = "kind";

  /** The argument with the arguments of the filter. */
  public static final String ARGS = "args";

  private final CharacterFilter filter;

  /**
   * Makes a factory from its arguments, and the Lindera filter.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is missing, unknown or wrong
   */
  public LinderaCharFilterFactory(Map<String, String> args) {
    super(args);
    String kind = require(args, KIND);
    String filterArgs = get(args, ARGS);
    if (!args.isEmpty()) {
      throw new IllegalArgumentException("Unknown parameters: " + args);
    }
    try {
      this.filter =
          filterArgs == null
              ? CharacterFilter.create(kind)
              : CharacterFilter.create(kind, filterArgs);
    } catch (LinderaException e) {
      throw new IllegalArgumentException("Cannot make the character filter " + kind, e);
    }
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaCharFilterFactory() {
    throw defaultCtorException();
  }

  @Override
  public LinderaCharFilter create(Reader input) {
    return new LinderaCharFilter(input, filter);
  }

  /** Filters the text of a query term that is not tokenized, such as a wildcard, as well. */
  @Override
  public Reader normalize(Reader input) {
    return create(input);
  }
}
