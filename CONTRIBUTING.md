# Contributing to Tend

Thanks for helping. Tend is used by families looking after someone with dementia, so changes aim
to be calm, clear and private: nothing leaves the phone.

## Before you start

- For anything bigger than a small fix, open an issue first so we can agree on the approach.
- Security problems go to a [private advisory](https://github.com/RevoltOfTheAtoms/tend/security/advisories/new),
  never a public issue. See [SECURITY.md](SECURITY.md).

## Making a change

1. Branch from `dev`, not `main`. `main` only holds released versions.
2. Enable the checks once per clone: `git config core.hooksPath .githooks`
3. Make the change, then run `scripts/check.sh` (Git Bash on Windows) until it passes.
4. Try it on a phone or emulator, in light and dark theme.
5. Open a pull request into `dev` and fill in the checklist.

Anything people can see also updates `README.md` and adds a line for families to the next
version's section in `CHANGELOG.md`.

[RELEASING.md](RELEASING.md) covers the checks, dependencies, dev test builds and releases in full.

By contributing you agree that your work is licensed under the project's
[GPL-3.0-or-later](LICENSE) licence and that you follow the [Code of Conduct](CODE_OF_CONDUCT.md).
