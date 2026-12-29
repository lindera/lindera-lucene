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

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.lucene.util.ResourceLoader;
import org.apache.lucene.util.ResourceLoaderAware;

/**
 * A factory of {@link LinderaTokenFilter}s for a Lindera filter that takes a list of parts of
 * speech, {@code tags}, which the factory reads from files.
 *
 * <p>The files are in UTF-8, with one part of speech on each line. A line that starts with {@code
 * #} is a comment.
 */
abstract class AbstractLinderaTagsFilterFactory extends AbstractLinderaTokenFilterFactory
    implements ResourceLoaderAware {
  /** The name of the argument, for the factories and for Lindera. */
  static final String TAGS = "tags";

  private String kind;

  /** The names of the files, separated by commas; null if there are none to read. */
  private String tagFiles;

  /** The arguments of the filter but for the parts of speech of the files. */
  private Map<String, ?> filterArgs;

  /** For the default constructor of a factory, which cannot make one. */
  AbstractLinderaTagsFilterFactory() {}

  /** Starts to read the arguments. */
  AbstractLinderaTagsFilterFactory(Map<String, String> args) {
    super(args);
  }

  /**
   * Makes the Lindera filter: at once if there are no files, and else when Lucene gives the {@link
   * ResourceLoader} to read them with.
   *
   * @param kind the name of the filter in Lindera
   * @param tagFiles the names of the files, separated by commas, or {@code null} for none
   * @param filterArgs the arguments of the filter, with the names they have in Lindera; the parts
   *     of speech of the files replace its {@code tags}
   * @throws IllegalArgumentException Lindera does not accept the arguments
   */
  final void makeFilter(String kind, String tagFiles, Map<String, ?> filterArgs) {
    if (tagFiles == null) {
      makeFilter(kind, filterArgs);
    } else {
      this.kind = kind;
      this.tagFiles = tagFiles;
      this.filterArgs = filterArgs;
    }
  }

  /**
   * Reads the files, and makes the Lindera filter.
   *
   * @param loader what reads the files
   * @throws IOException a file cannot be read
   * @throws IllegalArgumentException Lindera does not accept the arguments
   */
  @Override
  public void inform(ResourceLoader loader) throws IOException {
    if (tagFiles == null) {
      return;
    }
    List<String> tags = new ArrayList<>();
    for (String file : splitFileNames(tagFiles)) {
      tags.addAll(getLines(loader, file.trim()));
    }
    Map<String, Object> withTags = new HashMap<>(filterArgs);
    withTags.put(TAGS, tags);
    makeFilter(kind, withTags);
  }
}
