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

import dev.lindera.lucene.analysis.tokenattributes.LinderaTokenAttribute;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.OffsetAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionIncrementAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionLengthAttribute;

/** The tokens of an analyzer as text, for a test that compares two of them. */
final class LinderaTestTokens {
  private LinderaTestTokens() {}

  /** What an analyzer gives for a text: a line for each token, with all that the filters set. */
  static List<String> lines(Analyzer analyzer, String text) throws IOException {
    List<String> lines = new ArrayList<>();
    try (TokenStream stream = analyzer.tokenStream("field", text)) {
      CharTermAttribute term = stream.getAttribute(CharTermAttribute.class);
      OffsetAttribute offset = stream.getAttribute(OffsetAttribute.class);
      PositionIncrementAttribute increment = stream.getAttribute(PositionIncrementAttribute.class);
      PositionLengthAttribute length = stream.getAttribute(PositionLengthAttribute.class);
      LinderaTokenAttribute lindera = stream.getAttribute(LinderaTokenAttribute.class);
      stream.reset();
      while (stream.incrementToken()) {
        lines.add(
            String.join(
                " ",
                term.toString(),
                offset.startOffset() + "-" + offset.endOffset(),
                "+" + increment.getPositionIncrement(),
                "x" + length.getPositionLength(),
                lindera.getDetails().toString(),
                Long.toString(lindera.getWordId()),
                Boolean.toString(lindera.isUnknown()),
                lindera.getToken().dependency().toString()));
      }
      stream.end();
    }
    return lines;
  }

  /** The number of the terms of an analyzer for a text. */
  static int count(Analyzer analyzer, String text) throws IOException {
    try (TokenStream stream = analyzer.tokenStream("field", text)) {
      stream.reset();
      int count = 0;
      while (stream.incrementToken()) {
        count++;
      }
      stream.end();
      return count;
    }
  }

  /** The terms of an analyzer for a text, each with its position, and the position at the end. */
  static List<String> termsAndPositions(Analyzer analyzer, String text) throws IOException {
    List<String> terms = new ArrayList<>();
    try (TokenStream stream = analyzer.tokenStream("field", text)) {
      CharTermAttribute term = stream.getAttribute(CharTermAttribute.class);
      PositionIncrementAttribute increment = stream.getAttribute(PositionIncrementAttribute.class);
      stream.reset();
      int position = -1;
      while (stream.incrementToken()) {
        position += increment.getPositionIncrement();
        terms.add(term + "@" + position);
      }
      stream.end();
      terms.add("end@" + (position + increment.getPositionIncrement()));
    }
    return terms;
  }
}
