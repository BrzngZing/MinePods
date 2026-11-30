# Modifications

This file records changes made in this fork relative to upstream
[`librepods-org/librepods`](https://github.com/librepods-org/librepods), as required by
GNU GPL-3.0 section 5(a) ("carrying prominent notices stating that you modified it, and giving a relevant date").

Upstream is tracked as the git remote `upstream`. To review every change against upstream:

```bash
git fetch upstream
git log --oneline upstream/main..HEAD
git diff upstream/main...HEAD
```

## Baseline

| Item | Value |
| --- | --- |
| Upstream repository | https://github.com/librepods-org/librepods |
| Baseline commit | `89356c08cea3db0b6b54792d9329d09a87cc85fa` |
| Baseline date | 2026-11-09 |
| License | GPL-3.0 (unchanged, see `LICENSE`) |

## Change log

### 2026-11-30

- Added this `MODIFICATIONS.md`.
- Added a fork notice at the top of `README.md` identifying this repository as an unofficial fork.
- No source code, resource, build configuration, or license changes yet.

## License notice

LibrePods is licensed under the GNU General Public License v3.0. This fork is a derivative work and
remains under the same license. Original copyright notices in source files are preserved.

If binaries built from this fork are distributed, the corresponding source code must be made available
under GPL-3.0 (section 6), and the modifications above must be stated.
