# Documentation

This documentation is made with [mdBook](https://rust-lang.github.io/mdBook/). It is two books, with the same pages:

| Language | Source | Published at |
| --- | --- | --- |
| English | `docs/src` | <https://lindera.github.io/lindera-lucene/> |
| Japanese | `docs/ja/src` | <https://lindera.github.io/lindera-lucene/ja/> |

The API reference is not here: `./mvnw javadoc:javadoc` makes it from the doc comments.

## See a change

Install mdBook 0.5.4, the version that the CI uses, from its [releases](https://github.com/rust-lang/mdBook/releases/tag/v0.5.4). Then open a book in a browser. The page follows the changes of the files:

```shell
mdbook serve docs --open
mdbook serve docs/ja --open
```

## Rules

- Change both languages in the same pull request. The files have the same names, and the headings the same order.
- A new page needs a line in both files `SUMMARY.md`.
- An explanation has one place. `README.md` links to a page here, and does not repeat it. For what Lindera does, link to the [documentation of Lindera](https://lindera.github.io/lindera/).
- A whole program is a file of `examples/`, put in with `\{{#include ../../../examples/<file>:example}}`, and not a copy.
- Run the commands and the code, and paste their output.
- Link to the introduction, `README.md`, as `index.md`: mdBook publishes it as `index.html`, and turns a link to `README.md` into one to `README.html`, which does not exist.
- mdBook does not check the links to other pages and to headings: follow them in the browser.

## Publication

The workflow `deploy-docs.yml` builds both books on a pull request that changes `docs/`, a Java file of `examples/`, or the workflow, and publishes nothing. When the pull request is merged, it builds them again from `main` and publishes them on GitHub Pages.

The publication needs "GitHub Actions" as the source in the settings of the repository, under "Pages".

The search of mdBook finds no Japanese words, so the Japanese book has it turned off.
