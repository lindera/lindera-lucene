# Release

A version of lindera-lucene has the number of the version of Lindera that it depends on: lindera-lucene 7.5.0 depends on `dev.lindera:lindera` 7.5.0. A release of Lindera is followed by one here.

## The places of the version

| File | What has the version |
| --- | --- |
| `pom.xml` | `version` of the project, the property `lindera.version`, and the properties `lindera.test.ipadic.sha256`, `lindera.test.ko-dic.sha256`, `lindera.test.cc-cedict.sha256` and `lindera.test.dependency-ipadic.sha256`, the SHA-256 of `lindera-<name>-<version>.zip` |
| `docs/src/README.md`, `docs/ja/src/README.md` | The version of Lindera |
| `docs/src/guide/installation.md`, `docs/ja/src/guide/installation.md` | The dependency, and the archive of the dictionary |
| `docs/src/guide/troubleshooting.md`, `docs/ja/src/guide/troubleshooting.md` | The path of the jar in the warning |
| `docs/src/development/testing.md`, `docs/ja/src/development/testing.md` | The archives of the dictionaries and the model |
| This page, and that of the other language | The examples |
| `README.md` | The dependency, and the archive of the dictionary |

`git grep -nF 7.5.0`, with the version before, finds these places. GitHub gives the SHA-256 of the archives:

```shell
gh api repos/lindera/lindera/releases/tags/v7.5.0 \
  --jq '.assets[] | select(.name | IN("lindera-ipadic-7.5.0.zip", "lindera-ko-dic-7.5.0.zip",
      "lindera-cc-cedict-7.5.0.zip", "lindera-dependency-ipadic-7.5.0.zip"))
    | .name + " " + .digest'
```

```text
lindera-cc-cedict-7.5.0.zip sha256:3831ac82f23a52c54f0eaa1d3390d4ced8bd1f99f0ae6371de209c3ca1db15db
lindera-dependency-ipadic-7.5.0.zip sha256:1ba66e7246797b597e6c44863058395d5033e1a18889cc52c847c998919af415
lindera-ipadic-7.5.0.zip sha256:23bd946f916af2e0a3e92452d34c7c926cdfa6c27b8f6385f81ff2e7c70513b5
lindera-ko-dic-7.5.0.zip sha256:29e97e6f1463d85f276accaf05459bc4ec695a00551a0db7fe91719d15a68f14
```

## Make a release

1. Merge a pull request that changes the version in all these places, with the checks of the Regression workflow passed.
2. Start the workflow `release.yml` by hand on `main`. It runs the tests and makes the signed bundle for Maven Central, and publishes nothing.
3. On `main`, at the commit of the release, make the tag and push it:

   ```shell
   make tag
   ```

   `make tag` reads the version of `pom.xml`, and runs `git tag v<version>` and `git push origin v<version>`.

4. The tag starts `release.yml`, which:
   1. Stops if the tag is not the version of `pom.xml`.
   2. Checks the format and the Javadoc, and runs the tests on the platforms of the Regression workflow.
   3. Makes the GitHub release of the tag, with the notes that GitHub generates from the pull requests.
   4. Signs the jar, the jars of the sources and of the Javadoc, and the POM, uploads them to the Central Portal, and waits until Maven Central has them, unless it has the version already.

**A version on Maven Central cannot be deleted or replaced.** When the last step fails before the publication, run its job again.

## Try the bundle

This makes the bundle on a machine, without a signature, and uploads nothing:

```shell
./mvnw -Prelease -DskipTests -DskipUpload -Dgpg.skip deploy
```

The bundle is `target/central-publishing/central-bundle.zip`. The command also installs the library into the local Maven repository.

## Secrets

The secrets of the repository for the last step, which are the same as those of the repository of Lindera:

| Secret | What it is |
| --- | --- |
| `MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD` | The user token of the Central Portal, for the namespace `dev.lindera` |
| `MAVEN_GPG_PRIVATE_KEY` | The private key that signs, from `gpg --armor --export-secret-keys` |
| `MAVEN_GPG_PASSPHRASE` | The passphrase of the key |
