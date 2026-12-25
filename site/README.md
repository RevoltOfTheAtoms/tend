# Tend website

A one-page site in plain HTML and CSS: no build step and no dependencies.

Preview it from the repository root:

```bash
python -m http.server 8642 -d site
```

then open http://127.0.0.1:8642.

- Colours, type and corner sizes copy `Palette` in `app/src/main/java/app/tend/ui/theme/Theme.kt`.
  Change both together.
- `img/` holds the screenshots, which `README.md` uses too; `scripts/screenshots.sh` retakes them.
  `fonts/figtree.ttf` is a copy of the app's font.
- Feature text follows `README.md`. Keep facts the same in both.
