# Tasks — fixer-lame-size12

- [x] Read .orchestra/AGENT_PROTOCOL.md, BRIEF.md, SIZE_CONTEXT.md, RUN12_LAME_APK_DELTA.json
- [x] Diff contracts-only tree (1c43db5) vs encoder tree (40dc384): only lib-encoder-lame + wiring + LameMp3Transcoder
- [x] Inventory pinned arm64 APK (entries, compressed sums, lib/dex, ZIP local-header gaps)
- [x] Compare against fresh fdroid/playstore APKs in _integration12 outputs (same tree, no gaps)
- [x] Byte-exact accounting: content delta = lame .so per ABI + 22,810 B dex; remainder = ZIP padding gaps
- [x] ELF check: all LOAD p_align = 16384 incl. lame; lame unstripped trailing sections noted (no change)
- [x] Add lib-encoder-lame/.gitignore (/.cxx/, /build/)
- [x] Compile/dependency gate via shared 2-slot build-gate.ps1
- [x] Self-review diff; confirm no generated .cxx/build intermediates in own export
- [x] STATUS = DONE
