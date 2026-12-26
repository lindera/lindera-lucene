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
package dev.lindera.lucene.analysis.tokenattributes;

import dev.lindera.Token;
import java.util.List;
import org.apache.lucene.util.Attribute;

/**
 * The Lindera token behind the current term: its details from the dictionary (such as the part of
 * speech and the reading), the ID of its word, and whether the word is unknown.
 *
 * <p>{@link dev.lindera.lucene.analysis.LinderaTokenizer} sets it for each token. A token filter
 * that rewrites the term leaves it as the tokenizer set it.
 */
public interface LinderaTokenAttribute extends Attribute {

  /**
   * The Lindera token of the current term.
   *
   * @return the token, or {@code null} when there is none (before the first token, and after {@link
   *     org.apache.lucene.util.AttributeSource#clearAttributes()})
   */
  Token getToken();

  /**
   * Sets the Lindera token of the current term.
   *
   * @param token the token, or {@code null} for none
   */
  void setToken(Token token);

  /**
   * The details of the word from the dictionary, in the order of the schema of the dictionary: for
   * IPADIC, the part of speech in 4 levels, the conjugation type and form, the base form, the
   * reading and the pronunciation.
   *
   * @return the details, which cannot be changed, or {@code null} when there is no token
   */
  List<String> getDetails();

  /**
   * The ID of the word in the dictionary, an unsigned 32-bit number.
   *
   * @return the ID, or -1 when there is no token
   */
  long getWordId();

  /**
   * Whether the word is unknown: the dictionary does not have it, and Lindera made it from the
   * characters of the text.
   *
   * @return whether the word is unknown; {@code false} when there is no token
   */
  boolean isUnknown();
}
