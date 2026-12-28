# リリース

lindera-lucene の版の番号は、依存する Lindera の版の番号と同じです。lindera-lucene 7.4.3 は `dev.lindera:lindera` 7.4.3 に依存します。Lindera がリリースされたら、ここでもリリースします。

## 版を書く場所

| ファイル | 版を持つもの |
| --- | --- |
| `pom.xml` | プロジェクトの `version`、プロパティ `lindera.version`、`lindera-<辞書>-<版>.zip` の SHA-256 であるプロパティ `lindera.test.ipadic.sha256`、`lindera.test.ko-dic.sha256`、`lindera.test.cc-cedict.sha256` |
| `docs/src/README.md`、`docs/ja/src/README.md` | Lindera の版 |
| `docs/src/guide/installation.md`、`docs/ja/src/guide/installation.md` | 依存と、辞書の配布物 |
| `docs/src/guide/troubleshooting.md`、`docs/ja/src/guide/troubleshooting.md` | 警告に出る jar のパス |
| `docs/src/development/testing.md`、`docs/ja/src/development/testing.md` | 辞書の配布物 |
| このページと、もう一方の言語の同じページ | 例 |
| `README.md` | 依存と、辞書の配布物 |

前の版の番号で `git grep -nF 7.4.3` を流すと、これらの場所が見つかります。配布物の SHA-256 は GitHub から取れます。

```shell
gh api repos/lindera/lindera/releases/tags/v7.4.3 \
  --jq '.assets[] | select(.name | IN("lindera-ipadic-7.4.3.zip", "lindera-ko-dic-7.4.3.zip",
      "lindera-cc-cedict-7.4.3.zip"))
    | .name + " " + .digest'
```

```text
lindera-cc-cedict-7.4.3.zip sha256:c8457191b4857c7030e17bdfe75b2784b0942295776ef3249ff8dd622412e53c
lindera-ipadic-7.4.3.zip sha256:645f711b3e5f17deae814ffe64acbdb333b730122e5c1782d61d9c20eeccbc30
lindera-ko-dic-7.4.3.zip sha256:71233f174208aef0d93b0a509ce8470966fbc16ddf859bd3d9a2cd1d04035af8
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
