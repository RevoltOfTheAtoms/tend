# Tend website

A one-page site in plain HTML and CSS. Its words come from the main `README.md` and the version from
`gradle.properties`: `scripts/site.py` fills in each `{{name}}` in `index.html`, using only Python. To change what the site says, edit
the main `README.md`. For a feature, the site shows the first line of its bullet and leaves out the rest.

The *Website* workflow does this for every release, so nobody edits the site for a new feature.

Preview it from the repository root:

```bash
python scripts/site.py
python -m http.server 8642 -d build/site
```

then open http://127.0.0.1:8642.

- Colours, type and corner sizes copy `Palette` in `app/src/main/java/app/tend/ui/theme/Theme.kt`.
  Change both together.
- `img/` holds the screenshots, which `README.md` uses too; `scripts/screenshots.sh` retakes them.
  `fonts/figtree.ttf` is a copy of the app's font.
