# Installation

## The library

With Maven:

```xml
<dependency>
  <groupId>dev.lindera</groupId>
  <artifactId>lindera-lucene</artifactId>
  <version>7.4.3</version>
</dependency>
```

It brings `dev.lindera:lindera` 7.4.3, with its native libraries, and `lucene-core` and `lucene-analysis-common` 10.6.1.

7.4.3 is the first version for Maven Central. Until [Maven Central](https://central.sonatype.com/artifact/dev.lindera/lindera-lucene) has it, install it into the local Maven repository from the source:

```shell
git clone https://github.com/lindera/lindera-lucene.git
cd lindera-lucene
./mvnw install -DskipTests
```

## A dictionary

The native libraries embed no dictionary: the tokenizer loads a built dictionary from a directory. The [releases of Lindera](https://github.com/lindera/lindera/releases) have built dictionaries. For IPADIC, a dictionary of Japanese:

```shell
curl -LO https://github.com/lindera/lindera/releases/download/v7.4.3/lindera-ipadic-7.4.3.zip
unzip lindera-ipadic-7.4.3.zip -d /path/to
```

The dictionary is then the directory `/path/to/lindera-ipadic`. Take the dictionary of the version of Lindera that lindera-lucene depends on.

## The native access

lindera-java loads its native library with JNI. Java 24 and later print a warning when it does, unless the native access is enabled:

```shell
java --enable-native-access=ALL-UNNAMED ...
```
