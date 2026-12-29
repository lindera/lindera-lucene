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

import com.carrotsearch.randomizedtesting.generators.RandomPicks;
import dev.lindera.Dictionary;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.apache.lucene.tests.analysis.BaseTokenStreamTestCase;
import org.apache.lucene.tests.util.TestUtil;
import org.apache.lucene.util.QueryBuilder;

/** The tests that are the same for the analyzer of each language. */
abstract class LinderaAnalyzerTestCase extends BaseTokenStreamTestCase {
  /** The directory of the dictionary of the language. */
  abstract String dictionaryPath();

  /** The analyzer that needs only a dictionary. */
  abstract Analyzer create(Dictionary dictionary);

  /** The steps of the analyzer by their names, as the documentation has them. */
  abstract CustomAnalyzer custom() throws IOException;

  /** Texts, and parts of texts, for the comparison with {@link #custom()}. */
  abstract List<String> texts();

  /** The default analyzer, whose dictionary is closed before it is used. */
  final Analyzer analyzer() {
    try (Dictionary dictionary = Dictionary.load(dictionaryPath())) {
      return create(dictionary);
    }
  }

  /**
   * The names of the steps make an analyzer that gives the same terms, at the same positions, also
   * at the end. Only the offsets can differ, for a character that becomes several words.
   */
  public void testSameAsCustomAnalyzer() throws IOException {
    List<String> parts = texts();
    List<String> texts = new ArrayList<>(parts);
    texts.add("");
    for (int i = 0; i < 200 * RANDOM_MULTIPLIER; i++) {
      StringBuilder text = new StringBuilder(TestUtil.randomAnalysisString(random(), 20, false));
      for (int j = random().nextInt(10); j > 0; j--) {
        text.append(RandomPicks.randomFrom(random(), parts));
      }
      texts.add(text.toString());
    }
    try (Analyzer analyzer = analyzer();
        CustomAnalyzer custom = custom()) {
      for (String text : texts) {
        assertEquals(
            text,
            LinderaTestTokens.termsAndPositions(analyzer, text),
            LinderaTestTokens.termsAndPositions(custom, text));
        assertEquals(analyzer.normalize("field", text), custom.normalize("field", text));
      }
    }
  }

  /** Whether a phrase is found in a document whose field has these values. */
  final boolean findsPhrase(String phrase, String... values) throws IOException {
    try (Analyzer analyzer = analyzer();
        Directory directory = new ByteBuffersDirectory()) {
      try (IndexWriter writer = new IndexWriter(directory, new IndexWriterConfig(analyzer))) {
        Document document = new Document();
        for (String value : values) {
          document.add(new TextField("field", value, Field.Store.NO));
        }
        writer.addDocument(document);
      }
      try (DirectoryReader reader = DirectoryReader.open(directory)) {
        return new IndexSearcher(reader)
                .count(new QueryBuilder(analyzer).createPhraseQuery("field", phrase))
            > 0;
      }
    }
  }

  /** Closing the analyzer frees its Lindera tokenizer, which a stream then cannot use. */
  public void testClose() {
    Analyzer analyzer = analyzer();
    TokenStream stream = analyzer.tokenStream("field", texts().get(0));
    analyzer.close();
    analyzer.close();
    IllegalStateException e = expectThrows(IllegalStateException.class, stream::reset);
    assertTrue(e.getMessage(), e.getMessage().contains("closed"));
  }

  public void testClosedDictionary() {
    Dictionary dictionary = Dictionary.load(dictionaryPath());
    dictionary.close();
    expectThrows(IllegalStateException.class, () -> create(dictionary));
    expectThrows(NullPointerException.class, () -> create(null));
  }

  public void testRandomStrings() throws IOException {
    try (Analyzer analyzer = analyzer()) {
      checkRandomData(random(), analyzer, 200 * RANDOM_MULTIPLIER);
      checkRandomData(random(), analyzer, 3 * RANDOM_MULTIPLIER, 8192);
    }
  }
}
