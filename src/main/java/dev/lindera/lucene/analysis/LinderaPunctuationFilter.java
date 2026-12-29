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

import org.apache.lucene.analysis.FilteringTokenFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;

/**
 * Removes the terms that have only punctuation, symbols and spaces, such as {@code 。} and {@code
 * (}, for a text in any language. A removed term leaves a gap in the positions, so that a phrase
 * query does not match across it.
 *
 * <p>A dictionary gives most of these marks a part of speech, but not all: after NFKC, {@code （} is
 * {@code (}, which is an unknown word for IPADIC. This filter looks only at the characters. They
 * are those that the {@code JapaneseTokenizer} of Lucene discards.
 *
 * <p>A term that has a letter or a digit too, such as {@code c++}, is kept as it is. So is a symbol
 * above U+FFFF, such as most emoji, as in the {@code JapaneseTokenizer}.
 */
public final class LinderaPunctuationFilter extends FilteringTokenFilter {
  private final CharTermAttribute termAtt = addAttribute(CharTermAttribute.class);

  /**
   * Makes a token filter.
   *
   * @param input the tokens to filter
   */
  public LinderaPunctuationFilter(TokenStream input) {
    super(input);
  }

  @Override
  protected boolean accept() {
    for (int i = 0; i < termAtt.length(); i++) {
      if (!isPunctuation(termAtt.charAt(i))) {
        return true;
      }
    }
    return false;
  }

  private static boolean isPunctuation(char c) {
    return switch (Character.getType(c)) {
      case Character.SPACE_SEPARATOR,
          Character.LINE_SEPARATOR,
          Character.PARAGRAPH_SEPARATOR,
          Character.CONTROL,
          Character.FORMAT,
          Character.DASH_PUNCTUATION,
          Character.START_PUNCTUATION,
          Character.END_PUNCTUATION,
          Character.CONNECTOR_PUNCTUATION,
          Character.OTHER_PUNCTUATION,
          Character.MATH_SYMBOL,
          Character.CURRENCY_SYMBOL,
          Character.MODIFIER_SYMBOL,
          Character.OTHER_SYMBOL,
          Character.INITIAL_QUOTE_PUNCTUATION,
          Character.FINAL_QUOTE_PUNCTUATION ->
          true;
      default -> false;
    };
  }
}
