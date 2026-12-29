# リリース

lindera-lucene の版の番号は、依存する Lindera の版の番号と同じです。lindera-lucene 7.5.0 は `dev.lindera:lindera` 7.5.0 に依存します。Lindera がリリースされたら、ここでもリリースします。

## 版を書く場所

| ファイル | 版を持つもの |
| --- | --- |
| `pom.xml` | プロジェクトの `version`、プロパティ `lindera.version`、`lindera-<名前>-<版>.zip` の SHA-256 であるプロパティ `lindera.test.ipadic.sha256`、`lindera.test.ko-dic.sha256`、`lindera.test.cc-cedict.sha256`、`lindera.test.dependency-ipadic.sha256` |
| `docs/src/README.md`、`docs/ja/src/README.md` | Lindera の版 |
| `docs/src/guide/installation.md`、`docs/ja/src/guide/installation.md` | 依存と、辞書の配布物 |
| `docs/src/guide/troubleshooting.md`、`docs/ja/src/guide/troubleshooting.md` | 警告に出る jar のパス |
| `docs/src/development/testing.md`、`docs/ja/src/development/testing.md` | 辞書とモデルの配布物 |
| このページと、もう一方の言語の同じページ | 例 |
| `README.md` | 依存と、辞書の配布物 |

前の版の番号で `git grep -nF 7.5.0` を流すと、これらの場所が見つかります。配布物の SHA-256 は GitHub から取れます。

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

## リリースの手順

1. これらの場所の版をすべて変える pull request を、Regression のワークフローの検査が通った状態で merge します。
2. `main` で、ワークフロー `release.yml` を手動で起動します。テストを流し、Maven Central 用の署名付きの bundle を作ります。何も公開しません。
3. `main` のリリースの commit で、タグを作って push します。

   ```shell
   make tag
   ```

   `make tag` は `pom.xml` の版を読み、`git tag v<版>` と `git push origin v<版>` を流します。

4. タグが `release.yml` を起動し、次のことを行います。
   1. タグが `pom.xml` の版と違えば止めます。
   2. 整形と Javadoc を検査し、Regression のワークフローと同じプラットフォームでテストを流します。
   3. タグの GitHub のリリースを、GitHub が pull request から作るノートとともに作ります。
   4. Maven Central にその版がまだなければ、jar、ソースと Javadoc の jar、POM に署名して Central Portal にアップロードし、Maven Central に載るまで待ちます。

**Maven Central に出した版は、消すことも置き換えることもできません。** 最後の段階が公開の前に失敗したら、そのジョブを流し直します。

## bundle の試し方

次のコマンドは、手元で署名のない bundle を作り、何もアップロードしません。

```shell
./mvnw -Prelease -DskipTests -DskipUpload -Dgpg.skip deploy
```

bundle は `target/central-publishing/central-bundle.zip` です。このコマンドは、ライブラリをローカルの Maven リポジトリにも入れます。

## secret

最後の段階で使うリポジトリの secret です。値は Lindera のリポジトリのものと同じです。

| secret | 内容 |
| --- | --- |
| `MAVEN_CENTRAL_USERNAME`、`MAVEN_CENTRAL_PASSWORD` | namespace `dev.lindera` の Central Portal の user token |
| `MAVEN_GPG_PRIVATE_KEY` | 署名に使う秘密鍵。`gpg --armor --export-secret-keys` の出力です |
| `MAVEN_GPG_PASSPHRASE` | 鍵のパスフレーズ |
