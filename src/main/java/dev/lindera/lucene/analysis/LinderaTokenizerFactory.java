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

import dev.lindera.Dictionary;
import dev.lindera.LinderaException;
import dev.lindera.Mode;
import dev.lindera.TokenizerOptions;
import dev.lindera.UserDictionary;
import java.util.Map;
import org.apache.lucene.analysis.TokenizerFactory;
import org.apache.lucene.util.AttributeFactory;

/**
 * Makes {@link LinderaTokenizer}s, under the SPI name {@value #NAME}.
 *
 * <p>The arguments are:
 *
 * <ul>
 *   <li>{@code dictionary} (required): the directory of a built Lindera dictionary, such as the
 *       {@code lindera-ipadic} directory of an archive of the GitHub Releases of Lindera, or {@code
 *       embedded://<name>} for a dictionary the native library was built with
 *   <li>{@code userDictionary} (optional): a CSV file of words, or a built user dictionary, that
 *       adds words to the dictionary
 *   <li>{@code mode} (optional): {@code normal} (the default) or {@code decompose}, which splits
 *       compound words
 * </ul>
 *
 * <p>For example, with {@link org.apache.lucene.analysis.custom.CustomAnalyzer}:
 *
 * <pre>{@code
 * Analyzer analyzer =
 *     CustomAnalyzer.builder()
 *         .withTokenizer("lindera", "dictionary", "/path/to/lindera-ipadic")
 *         .build();
 * }</pre>
 *
 * <p>The factory loads the dictionary, the user dictionary and one Lindera tokenizer when it is
 * made, and all the tokenizers it creates share them, and give the dictionary to the {@link
 * LinderaTokenFilter}s after them. Their native memory is freed when the factory and its tokenizers
 * are no longer reachable.
 */
public final class LinderaTokenizerFactory extends TokenizerFactory {
  /** The SPI name of the factory. */
  public static final String NAME = "lindera";

  /** The argument that names the dictionary. */
  public static final String DICTIONARY = "dictionary";

  /** The argument that names the user dictionary. */
  public static final String USER_DICTIONARY = "userDictionary";

  /** The argument that names the mode. */
  public static final String MODE = "mode";

  private final Dictionary dictionary;
  private final dev.lindera.Tokenizer tokenizer;

  /**
   * Makes a factory from its arguments, and loads the dictionaries.
   *
   * @param args the arguments, which the factory consumes
   * @throws IllegalArgumentException an argument is missing, unknown or wrong, or a dictionary
   *     cannot be loaded
   */
  public LinderaTokenizerFactory(Map<String, String> args) {
    super(args);
    String dictionaryUri = require(args, DICTIONARY);
    String userDictionaryUri = get(args, USER_DICTIONARY);
    String modeName = get(args, MODE, "normal");
    if (!args.isEmpty()) {
      throw new IllegalArgumentException("Unknown parameters: " + args);
    }
    Mode mode;
    try {
      mode = Mode.parse(modeName);
    } catch (LinderaException e) {
      throw new IllegalArgumentException("Unknown mode: " + modeName, e);
    }
    this.dictionary = loadDictionary(dictionaryUri);
    // The native tokenizer keeps a reference of its own to the user dictionary, which is closed as
    // soon as the tokenizer is made.
    try (UserDictionary userDictionary =
        userDictionaryUri == null ? null : loadUserDictionary(userDictionaryUri, dictionary)) {
      this.tokenizer =
          dev.lindera.Tokenizer.create(
              dictionary,
              TokenizerOptions.builder().mode(mode).userDictionary(userDictionary).build());
    }
  }

  /**
   * Default constructor for the SPI, which cannot make a factory.
   *
   * @throws UnsupportedOperationException always
   */
  public LinderaTokenizerFactory() {
    throw defaultCtorException();
  }

  @Override
  public LinderaTokenizer create(AttributeFactory factory) {
    return new LinderaTokenizer(factory, tokenizer, dictionary);
  }

  private static Dictionary loadDictionary(String uri) {
    try {
      return Dictionary.load(uri);
    } catch (LinderaException e) {
      throw new IllegalArgumentException("Cannot load the dictionary " + uri, e);
    }
  }

  private static UserDictionary loadUserDictionary(String uri, Dictionary dictionary) {
    try {
      return UserDictionary.loadFor(uri, dictionary);
    } catch (LinderaException e) {
      throw new IllegalArgumentException("Cannot load the user dictionary " + uri, e);
    }
  }
}
