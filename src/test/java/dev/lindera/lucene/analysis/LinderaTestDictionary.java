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

/** The dictionaries of the tests, which the build downloads and unpacks (pom.xml). */
final class LinderaTestDictionary {
  /** The system property that the build sets to the directory the dictionaries are in. */
  static final String PROPERTY = "lindera.test.dictionaries";

  private LinderaTestDictionary() {}

  /**
   * The directory of IPADIC.
   *
   * @return the directory
   * @throws IllegalStateException the property is not set, or the dictionary is not there
   */
  static String path() {
    return path("lindera-ipadic");
  }

  /**
   * The directory of ko-dic.
   *
   * @return the directory
   * @throws IllegalStateException the property is not set, or the dictionary is not there
   */
  static String koDicPath() {
    return path("lindera-ko-dic");
  }

  /**
   * The directory of CC-CEDICT.
   *
   * @return the directory
   * @throws IllegalStateException the property is not set, or the dictionary is not there
   */
  static String ccCedictPath() {
    return path("lindera-cc-cedict");
  }

  /**
   * The model of the dependencies for IPADIC, which {@code japanese_dependency} needs.
   *
   * @return the file
   * @throws IllegalStateException the property is not set, or the directory of the model is not
   *     there
   */
  static String dependencyModel() {
    return Path.of(path("lindera-dependency-ipadic"), "dependency.model").toString();
  }

  private static String path(String name) {
    String directory = System.getProperty(PROPERTY);
    if (directory == null || !Files.isDirectory(Path.of(directory, name))) {
      throw new IllegalStateException(
          "The tests need the dictionary "
              + name
              + " in the directory that the system property "
              + PROPERTY
              + " names (got "
              + directory
              + "); run them with ./mvnw test, which downloads it");
    }
    return Path.of(directory, name).toString();
  }
}
