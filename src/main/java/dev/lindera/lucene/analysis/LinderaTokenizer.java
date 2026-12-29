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
import dev.lindera.Token;
import dev.lindera.lucene.analysis.tokenattributes.LinderaTokenAttribute;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.OffsetAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionIncrementAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionLengthAttribute;
import org.apache.lucene.util.AttributeFactory;

/**
 * A Lucene tokenizer that segments a text into the morphemes of a Lindera dictionary.
 *
 * <p>The tokenizer runs a Lindera tokenizer, which it does not own: the caller makes it, may share
 * it between any number of these tokenizers (a Lindera tokenizer may be used by several threads at
 * the same time), and closes it when none of them is used anymore. A Lindera tokenizer made by a
 * {@link dev.lindera.TokenizerBuilder} with token filters may be used too: the positions and
 * position lengths that its filters give (a gap where a token was removed, more than one position
 * for tokens merged into one) become the position increments and position lengths of the terms.
 *
 * <p>For each morpheme, the tokenizer sets the term to its surface, the offsets to its range in the
 * text (corrected through the character filters before the tokenizer), the position increment and
 * position length to its place among the morphemes, and {@link LinderaTokenAttribute} to the
 * Lindera token, which holds its details from the dictionary.
 *
 * <p>A {@link LinderaTokenFilter} after the tokenizer needs the dictionary of the tokens: give it
 * to the constructor. The caller keeps the dictionary too, and closes it when no tokenizer uses it
 * anymore.
 *
 * <p>Lindera tokenizes a whole text at once, so {@link #reset()} reads the whole input into memory
 * before the first token. A lone surrogate of the input, which has no UTF-8, is tokenized as the
 * replacement character U+FFFD; the offsets stay those of the input.
 */
public final class LinderaTokenizer extends Tokenizer {
  private static final int READ_BUFFER_SIZE = 4096;

  /** The character that a lone surrogate of the input becomes: U+FFFD. */
  private static final char REPLACEMENT_CHARACTER = (char) 0xFFFD;

  private final CharTermAttribute termAtt = addAttribute(CharTermAttribute.class);
  private final OffsetAttribute offsetAtt = addAttribute(OffsetAttribute.class);
  private final PositionIncrementAttribute posIncAtt =
      addAttribute(PositionIncrementAttribute.class);
  private final PositionLengthAttribute posLenAtt = addAttribute(PositionLengthAttribute.class);
  private final LinderaTokenAttribute linderaAtt = addAttribute(LinderaTokenAttribute.class);

  private final dev.lindera.Tokenizer tokenizer;

  /** The dictionary of the tokens, for the token filters; null when it was not given. */
  private final Dictionary dictionary;

  private final char[] readBuffer = new char[READ_BUFFER_SIZE];
  private final StringBuilder text = new StringBuilder();

  /** The tokens of the text, from {@link #reset()}; empty before it and after {@link #close()}. */
  private List<Token> tokens = List.of();

  /** The index of the next token in {@link #tokens}. */
  private int next;

  /** The position of the last token emitted, or -1 before the first one. */
  private int lastPosition;

  /**
   * Makes a tokenizer with the default attribute factory, for a chain with no {@link
   * LinderaTokenFilter}.
   *
   * @param tokenizer the Lindera tokenizer, which the caller keeps and closes
   */
  public LinderaTokenizer(dev.lindera.Tokenizer tokenizer) {
    this(DEFAULT_TOKEN_ATTRIBUTE_FACTORY, tokenizer);
  }

  /**
   * Makes a tokenizer with an attribute factory, for a chain with no {@link LinderaTokenFilter}.
   *
   * @param factory the attribute factory
   * @param tokenizer the Lindera tokenizer, which the caller keeps and closes
   */
  public LinderaTokenizer(AttributeFactory factory, dev.lindera.Tokenizer tokenizer) {
    super(factory);
    this.tokenizer = Objects.requireNonNull(tokenizer, "tokenizer");
    this.dictionary = null;
  }

  /**
   * Makes a tokenizer with the default attribute factory, whose tokens a {@link LinderaTokenFilter}
   * can filter.
   *
   * @param tokenizer the Lindera tokenizer, which the caller keeps and closes
   * @param dictionary the dictionary the Lindera tokenizer was made with, which the caller keeps
   *     and closes
   */
  public LinderaTokenizer(dev.lindera.Tokenizer tokenizer, Dictionary dictionary) {
    this(DEFAULT_TOKEN_ATTRIBUTE_FACTORY, tokenizer, dictionary);
  }

  /**
   * Makes a tokenizer with an attribute factory, whose tokens a {@link LinderaTokenFilter} can
   * filter.
   *
   * @param factory the attribute factory
   * @param tokenizer the Lindera tokenizer, which the caller keeps and closes
   * @param dictionary the dictionary the Lindera tokenizer was made with, which the caller keeps
   *     and closes
   */
  public LinderaTokenizer(
      AttributeFactory factory, dev.lindera.Tokenizer tokenizer, Dictionary dictionary) {
    super(factory);
    this.tokenizer = Objects.requireNonNull(tokenizer, "tokenizer");
    this.dictionary = Objects.requireNonNull(dictionary, "dictionary");
  }

  @Override
  public void reset() throws IOException {
    super.reset();
    tokens = List.of();
    next = 0;
    lastPosition = -1;
    text.setLength(0);
    for (int read = input.read(readBuffer); read != -1; read = input.read(readBuffer)) {
      text.append(readBuffer, 0, read);
    }
    replaceLoneSurrogates(text);
    try {
      tokens = tokenizer.tokenize(text.toString());
    } catch (LinderaException e) {
      throw new IOException("Lindera failed to tokenize the text", e);
    }
  }

  @Override
  public boolean incrementToken() throws IOException {
    if (next >= tokens.size()) {
      return false;
    }
    clearAttributes();
    Token token = tokens.get(next++);
    termAtt.setEmpty().append(token.surface());
    offsetAtt.setOffset(correctOffset(token.start()), correctOffset(token.end()));
    posIncAtt.setPositionIncrement(token.position() - lastPosition);
    posLenAtt.setPositionLength(token.positionLength());
    linderaAtt.setToken(token);
    linderaAtt.setDictionary(dictionary);
    lastPosition = token.position();
    return true;
  }

  @Override
  public void end() throws IOException {
    super.end();
    int finalOffset = correctOffset(text.length());
    offsetAtt.setOffset(finalOffset, finalOffset);
  }

  /**
   * Replaces each lone surrogate of a text with {@link #REPLACEMENT_CHARACTER}. A lone surrogate
   * has no UTF-8, so lindera-java refuses a text that has one; a character of the same length keeps
   * the offsets of the tokens those of the text.
   *
   * @param text the text, which is changed in place
   */
  static void replaceLoneSurrogates(StringBuilder text) {
    int length = text.length();
    for (int i = 0; i < length; i++) {
      char c = text.charAt(i);
      if (Character.isHighSurrogate(c)
          && i + 1 < length
          && Character.isLowSurrogate(text.charAt(i + 1))) {
        i++;
      } else if (Character.isSurrogate(c)) {
        text.setCharAt(i, REPLACEMENT_CHARACTER);
      }
    }
  }

  /**
   * Closes the input, and lets go of the tokens and the text. {@link #reset()} starts the next
   * stream from scratch.
   */
  @Override
  public void close() throws IOException {
    super.close();
    tokens = List.of();
    text.setLength(0);
  }
}
