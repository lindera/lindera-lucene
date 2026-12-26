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

// Analyzes a text with the Lindera tokenizer of a CustomAnalyzer, and prints each term with its
// offsets, position increment and details from the dictionary, one per line.
//
//     java --enable-native-access=ALL-UNNAMED -cp <classpath> examples/Tokenize.java \
//         <dictionary> [<text>]
//
// <dictionary> is the directory of a built Lindera dictionary, such as lindera-ipadic.

// ANCHOR: example
import dev.lindera.lucene.analysis.tokenattributes.LinderaTokenAttribute;
import java.io.IOException;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.OffsetAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionIncrementAttribute;

public final class Tokenize {
  public static void main(String[] args) throws IOException {
    if (args.length < 1) {
      System.err.println("usage: Tokenize <dictionary> [<text>]");
      System.exit(2);
    }
    String dictionary = args[0];
    String text = args.length > 1 ? args[1] : "関西国際空港限定トートバッグ";

    try (Analyzer analyzer =
            CustomAnalyzer.builder().withTokenizer("lindera", "dictionary", dictionary).build();
        TokenStream stream = analyzer.tokenStream("body", text)) {
      CharTermAttribute term = stream.addAttribute(CharTermAttribute.class);
      OffsetAttribute offset = stream.addAttribute(OffsetAttribute.class);
      PositionIncrementAttribute posInc = stream.addAttribute(PositionIncrementAttribute.class);
      LinderaTokenAttribute lindera = stream.addAttribute(LinderaTokenAttribute.class);
      stream.reset();
      while (stream.incrementToken()) {
        System.out.println(
            term
                + "\t"
                + offset.startOffset()
                + "-"
                + offset.endOffset()
                + "\t+"
                + posInc.getPositionIncrement()
                + "\t"
                + String.join(",", lindera.getDetails()));
      }
      stream.end();
    }
  }
}
// ANCHOR_END: example
