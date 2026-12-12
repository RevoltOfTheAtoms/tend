## What and why

## How it was checked

- [ ] Targets `dev` (only release pull requests from `dev` go into `main`)
- [ ] New features and bug fixes have unit tests
- [ ] `scripts/check.sh` passes
- [ ] Tried on a device or emulator, light and dark theme
- [ ] New text inputs use `limitInput` and `cleanLine`/`cleanText`, with tests (a Jazzer target in `.clusterfuzzlite/fuzzers` for new sanitizing logic)
