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

// Indexes three Chinese texts with Lucene, and searches them. Prints the terms of each text, and
// the texts that each query finds.
//
//     java --enable-native-access=ALL-UNNAMED -cp <classpath> examples/SearchChinese.java \
//         <dictionary> [<query>...]
//
// <dictionary> is the directory of a built CC-CEDICT dictionary of Lindera. Run it in the root of
// the repository: it reads examples/stopwords_zh.txt.

// ANCHOR: example
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.apache.lucene.util.QueryBuilder;

public final class SearchChinese {
  private static final List<String> TEXTS = List.of("我昨天在北京的图书馆看书。", "他喜欢喝咖啡。", "北京的冬天很冷！");

  // ANCHOR: analyzer
  private static Analyzer analyzer(String path) throws IOException {
    // The directory of the files that the arguments name.
    return CustomAnalyzer.builder(Path.of("examples"))
        .addCharFilter("linderaUnicodeNormalize")
        .withTokenizer("lindera", "dictionary", path)
        .addTokenFilter("linderaPunctuation")
        // CC-CEDICT has no parts of speech, so a file lists the words to remove.
        .addTokenFilter("stop", "words", "stopwords_zh.txt")
        .addTokenFilter("lowercase")
        .build();
  }

  // ANCHOR_END: analyzer

  public static void main(String[] args) throws IOException {
    if (args.length < 1) {
      System.err.println("usage: SearchChinese <dictionary> [<query>...]");
      System.exit(2);
    }
    List<String> queries =
        args.length > 1 ? List.of(args).subList(1, args.length) : List.of("图书馆", "北京", "喝咖啡");

    try (Analyzer analyzer = analyzer(args[0]);
        Directory directory = new ByteBuffersDirectory()) {
      try (IndexWriter writer = new IndexWriter(directory, new IndexWriterConfig(analyzer))) {
        for (String text : TEXTS) {
          Document document = new Document();
          document.add(new TextField("body", text, Field.Store.YES));
          writer.addDocument(document);
          System.out.println(text + " " + terms(analyzer, text));
        }
      }
      try (DirectoryReader reader = DirectoryReader.open(directory)) {
        IndexSearcher searcher = new IndexSearcher(reader);
        for (String text : queries) {
          System.out.println("Search for " + text);
          // The analyzer of the index makes the terms of the query too.
          Query query =
              new QueryBuilder(analyzer).createBooleanQuery("body", text, BooleanClause.Occur.MUST);
          if (query == null) {
            continue; // The analyzer removed all the words.
          }
          for (ScoreDoc hit : searcher.search(query, 10).scoreDocs) {
            System.out.println("  " + searcher.storedFields().document(hit.doc).get("body"));
          }
        }
      }
    }
  }

  private static List<String> terms(Analyzer analyzer, String text) throws IOException {
    List<String> terms = new ArrayList<>();
    try (TokenStream stream = analyzer.tokenStream("body", text)) {
      CharTermAttribute term = stream.addAttribute(CharTermAttribute.class);
      stream.reset();
      while (stream.incrementToken()) {
        terms.add(term.toString());
      }
      stream.end();
    }
    return terms;
  }
}
// ANCHOR_END: example
