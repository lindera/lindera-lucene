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
import dev.lindera.Dictionary;
import dev.lindera.Metadata;
import dev.lindera.Mode;
import dev.lindera.Schema;
import dev.lindera.TokenizerBuilder;
import dev.lindera.UserDictionary;
import dev.lindera.lucene.analysis.tokenattributes.LinderaTokenAttribute;
import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.FilteringTokenFilter;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.StopFilter;
import org.apache.lucene.analysis.StopwordAnalyzerBase;
import org.apache.lucene.analysis.TokenStream;

/**
 * What the analyzers of the languages have in common.
 *
 * <p>The character filters, the segmentation and the token filters of a language run in Lindera, in
 * one call for a text. Then the words of some parts of speech, the punctuation and the stop words
 * are removed, and the letters made lower case, in Java.
 */
abstract class AbstractLinderaAnalyzer extends StopwordAnalyzerBase {
  /** The parts of speech to remove. */
  private final StopTags stopTags;

  private final List<CharacterFilter> normalizers;
  private final dev.lindera.Tokenizer tokenizer;

  /**
   * Makes the Lindera tokenizer of the analyzer.
   *
   * @param dictionary the dictionary
   * @param userDictionary the words to add to the dictionary, or {@code null} for none
   * @param mode the mode of the segmentation
   * @param stopTags the parts of speech to remove
   * @param stopWords the terms to remove
   * @param normalizers makes the character filters, at least one, which the analyzer then owns
   * @param tokenFilters adds the token filters of the language to the tokenizer
   * @throws IllegalStateException a dictionary is closed
   */
  AbstractLinderaAnalyzer(
      Dictionary dictionary,
      UserDictionary userDictionary,
      Mode mode,
      StopTags stopTags,
      CharArraySet stopWords,
      Supplier<List<CharacterFilter>> normalizers,
      Consumer<TokenizerBuilder> tokenFilters) {
    super(Objects.requireNonNull(stopWords, "stopWords"));
    Objects.requireNonNull(dictionary, "dictionary");
    Objects.requireNonNull(mode, "mode");
    this.stopTags = stopTags;
    this.normalizers = normalizers.get();
    // An empty configuration, as new TokenizerBuilder() reads the one that the environment names.
    try (TokenizerBuilder builder = TokenizerBuilder.fromConfig(Map.of())) {
      builder.setDictionary(dictionary).setMode(mode);
      if (userDictionary != null) {
        builder.setUserDictionary(userDictionary);
      }
      this.normalizers.forEach(builder::appendCharacterFilter);
      tokenFilters.accept(builder);
      this.tokenizer = builder.build();
    } catch (RuntimeException e) {
      this.normalizers.forEach(CharacterFilter::close);
      throw e;
    }
  }

  @Override
  protected final TokenStreamComponents createComponents(String fieldName) {
    LinderaTokenizer source = new LinderaTokenizer(tokenizer);
    TokenStream result = source;
    if (!stopTags.tags().isEmpty()) {
      result = new StopTagFilter(result, stopTags);
    }
    result = new LowerCaseFilter(new LinderaPunctuationFilter(result));
    if (!stopwords.isEmpty()) {
      result = new StopFilter(result, stopwords);
    }
    return new TokenStreamComponents(source, result);
  }

  @Override
  protected final Reader initReaderForNormalization(String fieldName, Reader reader) {
    return LinderaCharFilter.chain(reader, normalizers);
  }

  @Override
  protected final TokenStream normalize(String fieldName, TokenStream in) {
    return new LowerCaseFilter(in);
  }

  /** Closes the analyzer, and frees its native tokenizer. */
  @Override
  public void close() {
    super.close();
    tokenizer.close();
    normalizers.forEach(CharacterFilter::close);
  }

  /**
   * The parts of speech to remove, and where the dictionary has the part of speech of a word.
   *
   * @param tags the parts of speech, each with all its levels, joined with commas
   * @param index the index of the first level in the details of a word
   * @param levels the number of the levels
   */
  record StopTags(Set<String> tags, int index, int levels) {
    /** No part of speech to remove. */
    static final StopTags NONE = new StopTags(Set.of(), 0, 0);

    /**
     * The parts of speech to remove from the words of a dictionary.
     *
     * @param tags the parts of speech, each with all its levels, joined with commas
     * @param dictionary the dictionary
     * @param field the name of the first level in the schema of the dictionary
     * @param levels the number of the levels
     * @throws IllegalStateException the dictionary is closed
     */
    static StopTags of(Set<String> tags, Dictionary dictionary, String field, int levels) {
      Objects.requireNonNull(dictionary, "dictionary");
      try (Metadata metadata = dictionary.metadata();
          Schema schema = metadata.dictionarySchema()) {
        // The first detail, as in Lindera, for a dictionary without the field.
        int index = Math.max(0, schema.customFields().indexOf(field));
        return new StopTags(Set.copyOf(tags), index, levels);
      }
    }

    /** Whether the part of speech that a word has in its details is one to remove. */
    boolean match(List<String> details) {
      int from = Math.min(index, details.size());
      int to = Math.min(from + levels, details.size());
      return tags.contains(String.join(",", details.subList(from, to)));
    }
  }

  /**
   * Removes the words of the stop tags. It does the work of {@code japanese_stop_tags} and {@code
   * korean_stop_tags}, which could run in the pipeline of Lindera, but could then not tell {@link
   * #end()} how many tokens they removed at the end of the text.
   */
  private static final class StopTagFilter extends FilteringTokenFilter {
    private final StopTags stopTags;
    private final LinderaTokenAttribute linderaAtt = addAttribute(LinderaTokenAttribute.class);

    StopTagFilter(TokenStream input, StopTags stopTags) {
      super(input);
      this.stopTags = stopTags;
    }

    @Override
    protected boolean accept() {
      return !stopTags.match(linderaAtt.getDetails());
    }
  }
}
