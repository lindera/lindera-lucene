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

// Analyzes a text with LinderaAnalyzer, and with the character filter, the tokenizer and the token
// filters of Lindera in a CustomAnalyzer. Prints each term with its offsets and position increment.
//
//     java --enable-native-access=ALL-UNNAMED -cp <classpath> examples/Analyze.java \
//         <dictionary> [<text>]
//
// <dictionary> is the directory of a built IPADIC dictionary of Lindera.

// ANCHOR: example
import dev.lindera.Dictionary;
import dev.lindera.lucene.analysis.LinderaAnalyzer;
import java.io.IOException;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.OffsetAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionIncrementAttribute;

public final class Analyze {
  public static void main(String[] args) throws IOException {
    if (args.length < 1) {
      System.err.println("usage: Analyze <dictionary> [<text>]");
      System.exit(2);
    }
    String path = args[0];
    String text = args.length > 1 ? args[1] : "Ｌｉｎｄｅｒａのｻｰﾊﾞｰを東京で動かした。";

    try (Dictionary dictionary = Dictionary.load(path);
        Analyzer analyzer = new LinderaAnalyzer(dictionary)) {
      print("LinderaAnalyzer", analyzer, text);
    }

    try (Analyzer analyzer =
        CustomAnalyzer.builder()
            .addCharFilter("lindera", "kind", "unicode_normalize", "args", "{\"kind\": \"nfkc\"}")
            .withTokenizer("lindera", "dictionary", path)
            .addTokenFilter(
                "lindera", "kind", "japanese_stop_tags", "args", "{\"tags\": [\"記号,句点\"]}")
            .addTokenFilter("lindera", "kind", "japanese_reading_form")
            .build()) {
      print("CustomAnalyzer", analyzer, text);
    }
  }

  private static void print(String name, Analyzer analyzer, String text) throws IOException {
    System.out.println(name);
    try (TokenStream stream = analyzer.tokenStream("body", text)) {
      CharTermAttribute term = stream.addAttribute(CharTermAttribute.class);
      OffsetAttribute offset = stream.addAttribute(OffsetAttribute.class);
      PositionIncrementAttribute posInc = stream.addAttribute(PositionIncrementAttribute.class);
      stream.reset();
      while (stream.incrementToken()) {
        System.out.printf(
            "  %s\t%d-%d\t+%d%n",
            term, offset.startOffset(), offset.endOffset(), posInc.getPositionIncrement());
      }
      stream.end();
    }
  }
}
// ANCHOR_END: example
