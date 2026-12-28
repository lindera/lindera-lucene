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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.apache.lucene.analysis.TokenFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.OffsetAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionIncrementAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionLengthAttribute;

/**
 * A Lucene token filter that runs a token filter of Lindera, such as {@code japanese_base_form} or
 * {@code japanese_stop_tags}.
 *
 * <p>It comes after a {@link LinderaTokenizer} that was made with its dictionary: the filter reads
 * the details of the tokens and the dictionary from {@link LinderaTokenAttribute}. Token filters of
 * Lucene may come before, between and after. What they did to the terms, the offsets and the
 * positions is what the Lindera filter gets; a token that has no Lindera token, as one that a
 * synonym filter added, is an unknown word with no details.
 *
 * <p>It does not own the Lindera filter: the caller makes it, may share it between any number of
 * these (a Lindera filter may be used by several threads at the same time), and closes it when none
 * of them is used anymore.
 *
 * <p>A Lindera filter may join, split and remove tokens, so it gets all the tokens of the text at
 * once: the first {@link #incrementToken()} reads the whole input. The filter sets the term, the
 * offsets, the position increment, the position length and {@link LinderaTokenAttribute}. The other
 * attributes of its input, such as {@link
 * org.apache.lucene.analysis.tokenattributes.KeywordAttribute}, are lost: put the filters that set
 * them after it.
 *
 * <p>Each of these filters is one more call of the native library, with all the tokens. For several
 * filters in a row, a Lindera tokenizer with the filters in its pipeline ({@link
 * dev.lindera.TokenizerBuilder#appendTokenFilter(dev.lindera.TokenFilter)}) is faster.
 */
public final class LinderaTokenFilter extends TokenFilter {
  private final CharTermAttribute termAtt = addAttribute(CharTermAttribute.class);
  private final OffsetAttribute offsetAtt = addAttribute(OffsetAttribute.class);
  private final PositionIncrementAttribute posIncAtt =
      addAttribute(PositionIncrementAttribute.class);
  private final PositionLengthAttribute posLenAtt = addAttribute(PositionLengthAttribute.class);
  private final LinderaTokenAttribute linderaAtt = addAttribute(LinderaTokenAttribute.class);

  private final dev.lindera.TokenFilter filter;

  /** The filtered tokens; null until the input is read. */
  private List<Token> tokens;

  /** The dictionary of the tokens. */
  private Dictionary dictionary;

  /** The index of the next token in {@link #tokens}. */
  private int next;

  /** The position of the last token emitted, or -1 before the first one. */
  private int lastPosition;

  /** The number of positions at the end of the input whose tokens the filter removed. */
  private int removedAtEnd;

  /**
   * Makes a token filter.
   *
   * @param input the tokens to filter
   * @param filter the Lindera filter, which the caller keeps and closes
   */
  public LinderaTokenFilter(TokenStream input, dev.lindera.TokenFilter filter) {
    super(input);
    this.filter = Objects.requireNonNull(filter, "filter");
  }

  @Override
  public void reset() throws IOException {
    super.reset();
    tokens = null;
    dictionary = null;
    next = 0;
    lastPosition = -1;
    removedAtEnd = 0;
  }

  /**
   * {@inheritDoc}
   *
   * @throws IllegalStateException the tokens have no dictionary, as there is no {@link
   *     LinderaTokenizer} before the filter, or it was made without its dictionary
   */
  @Override
  public boolean incrementToken() throws IOException {
    if (tokens == null) {
      tokens = filterInput();
    }
    if (next >= tokens.size()) {
      return false;
    }
    clearAttributes();
    Token token = tokens.get(next++);
    termAtt.setEmpty().append(token.surface());
    offsetAtt.setOffset(token.start(), token.end());
    posIncAtt.setPositionIncrement(token.position() - lastPosition);
    posLenAtt.setPositionLength(token.positionLength());
    linderaAtt.setToken(token);
    linderaAtt.setDictionary(dictionary);
    lastPosition = token.position();
    return true;
  }

  /** Reads all the tokens of the input, and filters them. */
  private List<Token> filterInput() throws IOException {
    List<Token> read = new ArrayList<>();
    int position = -1;
    while (input.incrementToken()) {
      position += posIncAtt.getPositionIncrement();
      read.add(currentToken(position));
      if (dictionary == null) {
        dictionary = linderaAtt.getDictionary();
      }
    }
    if (read.isEmpty()) {
      return read;
    }
    if (dictionary == null) {
      throw new IllegalStateException(
          "The tokens have no Lindera dictionary: LinderaTokenFilter comes after a LinderaTokenizer"
              + " that was made with its dictionary");
    }
    List<Token> filtered;
    try {
      filtered = filter.apply(read, dictionary);
    } catch (LinderaException e) {
      throw new IOException("Lindera failed to filter the tokens", e);
    }
    removedAtEnd = removedAtEnd(read, filtered);
    return filtered;
  }

  /** The Lindera token of the current state of the attributes, at a position. */
  private Token currentToken(int position) {
    Token token = linderaAtt.getToken();
    int start = offsetAtt.startOffset();
    int end = offsetAtt.endOffset();
    int positionLength = posLenAtt.getPositionLength();
    if (token != null
        && token.start() == start
        && token.end() == end
        && token.position() == position
        && token.positionLength() == positionLength
        && token.surface().contentEquals(termAtt)) {
      return token;
    }
    // A filter of Lucene may have cut a term between two surrogates.
    StringBuilder term = new StringBuilder(termAtt);
    LinderaTokenizer.replaceLoneSurrogates(term);
    Token.Builder builder =
        Token.builder(term.toString(), start, end, position).positionLength(positionLength);
    if (token == null) {
      return builder.unknown(true).build();
    }
    return builder
        .wordId(token.wordId())
        .unknown(token.isUnknown())
        .details(token.details())
        .dependency(token.dependency().orElse(null))
        .build();
  }

  /**
   * The number of positions after the last filtered token where a token was removed. It is counted
   * between the positions where the tokens start, as the filters of Lucene do: a token that spans a
   * removed one does not hide it. A token that the filter joined with those after it is not a
   * removed one, so the positions that the joined token took over do not count.
   */
  private static int removedAtEnd(List<Token> read, List<Token> filtered) {
    int lastPosition = read.get(read.size() - 1).position();
    if (filtered.isEmpty()) {
      return lastPosition + 1;
    }
    Token last = filtered.get(filtered.size() - 1);
    int removed = lastPosition - last.position();
    boolean joined =
        read.stream()
            .noneMatch(token ->
                token.position() == last.position()
                    && token.positionLength() >= last.positionLength());
    if (joined) {
      removed -= last.positionLength() - 1;
    }
    return Math.max(0, removed);
  }

  /** Adds the positions of the tokens that the filter removed at the end of the input. */
  @Override
  public void end() throws IOException {
    super.end();
    posIncAtt.setPositionIncrement(posIncAtt.getPositionIncrement() + removedAtEnd);
  }

  /** Closes the input, and lets go of the tokens. */
  @Override
  public void close() throws IOException {
    super.close();
    tokens = null;
    dictionary = null;
  }
}
