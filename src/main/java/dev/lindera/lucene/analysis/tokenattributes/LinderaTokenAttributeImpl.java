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
package dev.lindera.lucene.analysis.tokenattributes;

import dev.lindera.Token;
import java.util.List;
import org.apache.lucene.util.AttributeImpl;
import org.apache.lucene.util.AttributeReflector;

/**
 * The implementation of {@link LinderaTokenAttribute}, which keeps the Lindera token. A Lindera
 * token is a value that threads may read at the same time, so copies of the attribute share it.
 */
public class LinderaTokenAttributeImpl extends AttributeImpl implements LinderaTokenAttribute {
  private Token token;

  /** Makes an attribute with no token. */
  public LinderaTokenAttributeImpl() {}

  @Override
  public Token getToken() {
    return token;
  }

  @Override
  public void setToken(Token token) {
    this.token = token;
  }

  @Override
  public List<String> getDetails() {
    return token == null ? null : token.details();
  }

  @Override
  public long getWordId() {
    return token == null ? -1 : token.wordId();
  }

  @Override
  public boolean isUnknown() {
    return token != null && token.isUnknown();
  }

  @Override
  public void clear() {
    token = null;
  }

  @Override
  public void copyTo(AttributeImpl target) {
    ((LinderaTokenAttribute) target).setToken(token);
  }

  @Override
  public void reflectWith(AttributeReflector reflector) {
    reflector.reflect(LinderaTokenAttribute.class, "details", getDetails());
    reflector.reflect(LinderaTokenAttribute.class, "wordId", getWordId());
    reflector.reflect(LinderaTokenAttribute.class, "unknown", isUnknown());
  }
}
