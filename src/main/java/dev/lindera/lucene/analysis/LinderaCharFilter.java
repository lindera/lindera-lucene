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
import dev.lindera.FilteredText;
import dev.lindera.LinderaException;
import java.io.IOException;
import java.io.Reader;
import java.util.Objects;
import org.apache.lucene.analysis.CharFilter;

/**
 * A Lucene character filter that runs a character filter of Lindera, such as {@code
 * unicode_normalize} or {@code japanese_iteration_mark}.
 *
 * <p>It does not own the Lindera filter: the caller makes it, may share it between any number of
 * these (a Lindera filter may be used by several threads at the same time), and closes it when none
 * of them is used anymore.
 *
 * <p>Lindera filters a whole text at once, so the first read reads the whole input into memory. A
 * lone surrogate of the input, which has no UTF-8, becomes the replacement character U+FFFD.
 *
 * <p>The offsets of the tokens after the filter are corrected to those of the input. Lucene does
 * not tell a character filter whether an offset is the start or the end of a token, so an offset
 * between the characters that the filter wrote for one character is always the start of that
 * character: when {@code ㍿} becomes {@code 株式会社} and is split into {@code 株式} and {@code 会社}, the
 * first one starts and ends where {@code ㍿} starts. A Lindera tokenizer with the filter in its
 * pipeline ({@link dev.lindera.TokenizerBuilder#appendCharacterFilter(CharacterFilter)}) gives both
 * the whole of {@code ㍿}.
 */
public final class LinderaCharFilter extends CharFilter {
  private static final int READ_BUFFER_SIZE = 4096;

  private final CharacterFilter filter;

  /** What the filter made of the input; null until the first read. */
  private FilteredText filtered;

  /** The length of the input, once it is read. */
  private int inputLength;

  /** The index of the next character of the filtered text to read. */
  private int next;

  /**
   * Makes a character filter.
   *
   * @param input the text to filter
   * @param filter the Lindera filter, which the caller keeps and closes
   */
  public LinderaCharFilter(Reader input, CharacterFilter filter) {
    super(input);
    this.filter = Objects.requireNonNull(filter, "filter");
  }

  @Override
  public int read(char[] buffer, int offset, int length) throws IOException {
    Objects.checkFromIndexSize(offset, length, buffer.length);
    if (length == 0) {
      return 0;
    }
    if (filtered == null) {
      filtered = filterInput();
    }
    String text = filtered.text();
    int count = Math.min(length, text.length() - next);
    if (count == 0) {
      return -1;
    }
    text.getChars(next, next + count, buffer, offset);
    next += count;
    return count;
  }

  private FilteredText filterInput() throws IOException {
    StringBuilder text = new StringBuilder();
    char[] buffer = new char[READ_BUFFER_SIZE];
    for (int read = input.read(buffer); read != -1; read = input.read(buffer)) {
      text.append(buffer, 0, read);
    }
    LinderaTokenizer.replaceLoneSurrogates(text);
    inputLength = text.length();
    try {
      return filter.apply(text.toString());
    } catch (LinderaException e) {
      throw new IOException("Lindera failed to filter the text", e);
    }
  }

  @Override
  protected int correct(int currentOff) {
    if (filtered == null) {
      return currentOff;
    }
    // The end is that of the input, also when the filter deleted the last characters: Lucene adds
    // it to the offsets of the next value of the field.
    return currentOff < filtered.text().length() ? filtered.correctOffset(currentOff) : inputLength;
  }
}
