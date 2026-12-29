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

/**
 * Lucene analysis components backed by Lindera, a morphological analysis engine for CJK text.
 *
 * <p>{@link dev.lindera.lucene.analysis.LinderaTokenizer} segments a text into the morphemes of a
 * Lindera dictionary. {@link dev.lindera.lucene.analysis.LinderaCharFilter} and {@link
 * dev.lindera.lucene.analysis.LinderaTokenFilter} run any character filter and any token filter of
 * Lindera before and after it. Each has a factory with the SPI name {@code lindera}.
 *
 * <p>The filters of Lindera for Japanese and Korean, and its normalization of Unicode, also have a
 * factory each, with a name of their own, such as {@code linderaJapaneseBaseForm}, and with plain
 * arguments. {@link dev.lindera.lucene.analysis.LinderaPunctuationFilter} removes the terms that
 * are only punctuation, for any language.
 *
 * <p>{@link dev.lindera.lucene.analysis.LinderaJapaneseAnalyzer}, {@link
 * dev.lindera.lucene.analysis.LinderaKoreanAnalyzer} and {@link
 * dev.lindera.lucene.analysis.LinderaChineseAnalyzer} are analyzers for searching text in each
 * language. They need only a dictionary.
 */
package dev.lindera.lucene.analysis;
