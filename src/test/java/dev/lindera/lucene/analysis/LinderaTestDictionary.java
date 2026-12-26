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

import java.nio.file.Files;
import java.nio.file.Path;

/** The dictionary of the tests: IPADIC, which the build downloads and unpacks (pom.xml). */
final class LinderaTestDictionary {
  /** The system property that the build sets to the directory of the dictionary. */
  static final String PROPERTY = "lindera.test.dictionary";

  private LinderaTestDictionary() {}

  /**
   * The directory of the dictionary.
   *
   * @return the directory
   * @throws IllegalStateException the property is not set, or names no directory
   */
  static String path() {
    String path = System.getProperty(PROPERTY);
    if (path == null || !Files.isDirectory(Path.of(path))) {
      throw new IllegalStateException(
          "The tests need the directory of a Lindera IPADIC dictionary in the system property "
              + PROPERTY
              + " (got "
              + path
              + "); run them with ./mvnw test, which downloads it");
    }
    return path;
  }
}
