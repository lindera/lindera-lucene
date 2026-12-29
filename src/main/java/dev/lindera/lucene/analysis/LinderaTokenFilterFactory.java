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
 * Makes {@link LinderaTokenFilter}s, under the SPI name {@value #NAME}.
 *
 * <p>The arguments are:
 *
 * <ul>
 *   <li>{@code kind} (required): the name of a token filter of Lindera, such as {@code
 *       japanese_stop_tags}
 *   <li>{@code args}: the arguments of that filter, as a JSON object; required when the filter
 *       needs some
 * </ul>
 *
 * <p>For example, with {@link org.apache.lucene.analysis.custom.CustomAnalyzer}:
 *
 * <pre>{@code
 * String particles =
 *     """
 *     {"tags": ["助詞,係助詞"]}
 *     """;
 * Analyzer analyzer =
 *     CustomAnalyzer.builder()
 *         .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
 *         .addTokenFilter("lindera", "kind", "japanese_base_form")
 *         .addTokenFilter("lindera", "kind", "japanese_stop_tags", "args", particles)
 *         .build();
 * }</pre>
 *
 * <p>The factory makes one Lindera filter, which all the token filters it creates share. Its native
 * memory is freed when the factory and its token filters are no longer reachable.
 *
 * <p>A query term that is not tokenized, such as a wildcard, is not filtered, as it has no
 * dictionary. To write such terms in lower case, use the {@code lowercase} filter of Lucene in
 * place of the one of Lindera.
 */
public final class LinderaTokenFilterFactory extends TokenFilterFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "lindera";

  /** The argument that names the filter. */
  public static final String KIND = "kind";

  /** The argument with the arguments of the filter. */
  public static final String ARGS = "args";

  private final dev.lindera.TokenFilter filter;

  /**
   * Makes a factory from its arguments, and the Lindera filter.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is missing, unknown or wrong, or a file that the
   *     arguments name cannot be read
   */
  public LinderaTokenFilterFactory(Map<String, String> args) {
    super(args);
    String kind = require(args, KIND);
    String filterArgs = get(args, ARGS);
    if (!args.isEmpty()) {
      throw new IllegalArgumentException("Unknown parameters: " + args);
    }
    try {
      this.filter =
          filterArgs == null
              ? dev.lindera.TokenFilter.create(kind)
              : dev.lindera.TokenFilter.create(kind, filterArgs);
    } catch (LinderaException e) {
      throw new IllegalArgumentException("Cannot make the token filter " + kind, e);
    }
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaTokenFilterFactory() {
    throw defaultCtorException();
  }

  @Override
  public LinderaTokenFilter create(TokenStream input) {
    return new LinderaTokenFilter(input, filter);
  }
}
