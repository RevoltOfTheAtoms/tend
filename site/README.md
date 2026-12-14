# Tend website

A one-page site in plain HTML and CSS: no build step and no dependencies.

Preview it from the repository root:

```bash
python -m http.server 8642 -d site
```

then open http://127.0.0.1:8642.

- Colours, type and corner sizes copy `Palette` in `app/src/main/java/app/tend/ui/theme/Theme.kt`.
  Change both together.
- `img/` holds copies of `docs/screenshots/`, and `fonts/figtree.ttf` is the app's font. Copy them
  again after new screenshots.
- Feature text follows `README.md`. Keep facts the same in both.
