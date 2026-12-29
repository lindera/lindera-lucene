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
import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The normalization of Korean text: NFKC, but for the letters of Hangul that stand alone, such as
 * ㅋ.
 *
 * <p>NFKC makes such a letter one of the block Hangul Jamo, which is not in ko-dic: ㅋㅋㅋ is an
 * interjection there, and what NFKC makes of it is an unknown word. Here it stays a letter of the
 * block Hangul Compatibility Jamo, and a half-width one, or one in a circle, becomes that letter.
 * Two of the block are no letters in a text, and without a change would be a part of the word after
 * them:
 *
 * <ul>
 *   <li>ㆍ (U+318D), which is written between words, becomes the middle dot, as the {@code
 *       KoreanTokenizer} of Lucene takes it for punctuation
 *   <li>the filler (U+3164), which looks like a blank, becomes a space
 * </ul>
 *
 * <p>Two filters of Lindera do it: {@code mapping}, for each character that NFKC changes and NFC
 * does not, and then {@code unicode_normalize}, with NFC.
 */
final class KoreanNormalization {
  /** The letters of Hangul Compatibility Jamo. */
  private static final char FIRST_LETTER = '\u3131';

  private static final char LAST_LETTER = '\u318E';
  private static final char FILLER = '\u3164';
  private static final char ARAEA = '\u318D';

  /** The last code point to look at. No character after it has a compatibility form. */
  private static final int LAST = 0x1FFFF;

  private static final Map<String, String> MAPPING = mapping();

  private KoreanNormalization() {}

  /** Makes the character filters, in their order. The caller closes them. */
  static List<CharacterFilter> createFilters() {
    return List.of(
        CharacterFilter.create("mapping", Map.of("mapping", MAPPING)),
        CharacterFilter.create("unicode_normalize", Map.of("kind", "nfc")));
  }

  private static Map<String, String> mapping() {
    // From what NFKC makes of a letter, which is one character, back to the letter.
    Map<Character, Character> letters = new HashMap<>();
    for (char c = FIRST_LETTER; c <= LAST_LETTER; c++) {
      letters.put(nfkc(Character.toString(c)).charAt(0), c);
    }
    letters.put(nfkc(Character.toString(FILLER)).charAt(0), ' ');
    letters.put(nfkc(Character.toString(ARAEA)).charAt(0), '\u00B7');

    Map<String, String> mapping = new HashMap<>();
    for (int c = Character.MIN_CODE_POINT; c <= LAST; c++) {
      String text = Character.toString(c);
      String nfkc = nfkc(text);
      if (nfkc.equals(Normalizer.normalize(text, Normalizer.Form.NFC))) {
        continue;
      }
      StringBuilder normal = new StringBuilder(nfkc);
      for (int i = 0; i < normal.length(); i++) {
        normal.setCharAt(i, letters.getOrDefault(normal.charAt(i), normal.charAt(i)));
      }
      if (!normal.toString().equals(text)) {
        mapping.put(text, normal.toString());
      }
    }
    return Map.copyOf(mapping);
  }

  private static String nfkc(String text) {
    return Normalizer.normalize(text, Normalizer.Form.NFKC);
  }
}
