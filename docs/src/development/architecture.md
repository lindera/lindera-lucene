# Architecture

lindera-lucene is a layer between two libraries, and holds no analysis of its own:

| Layer | What it has |
| --- | --- |
| Lindera, in Rust | The dictionaries, the segmentation, and the filters |
| lindera-java, `dev.lindera:lindera` | The API of Lindera in Java, over JNI, and the native libraries. It does not depend on Lucene |
| lindera-lucene | The types of Lucene over lindera-java |

What Lindera can do for all its bindings belongs in Lindera or in lindera-java. Here is only what needs a type of Lucene: the life cycle of a `TokenStream`, the attributes, and the factories for the SPI.

## Files

| File | Content |
| --- | --- |
| `LinderaTokenizer.java` | The `Tokenizer`. `reset()` reads the input and tokenizes all of it in one call of lindera-java; `incrementToken()` copies one token to the attributes |
| `LinderaTokenizerFactory.java` | The `TokenizerFactory`. It reads the arguments, loads the dictionaries, and keeps one Lindera tokenizer for all that it creates |
| `tokenattributes/LinderaTokenAttribute.java`, `LinderaTokenAttributeImpl.java` | The attribute with the token of Lindera |
| `META-INF/services/org.apache.lucene.analysis.TokenizerFactory` | The entry of the factory for the SPI |

They are in the package `dev.lindera.lucene.analysis`, under `src/main/`.

## Native memory

The dictionaries and the Lindera tokenizer are in native memory. `LinderaTokenizer` never closes the Lindera tokenizer that it was given. A factory of Lucene has no `close`, so that of `LinderaTokenizerFactory` is freed by lindera-java, after the garbage collector finds that nothing refers to it.
