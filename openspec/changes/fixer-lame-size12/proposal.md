# fixer-lame-size12 — LAME APK-size diagnosis (run 12)

Why: Parent measured +16,368,040 B (arm64) / +11,616,682 B (armeabi-v7a) /
+17,269,154 B (x86) / +17,383,845 B (x86_64) / +17,384,081 B (universal)
between same-revision2 contracts-only APKs and encoder-added APKs, while the
arm64 libssilencce-lame.so is only 1,492,208 B. The discrepancy had to be
explained from package evidence, not guessed.

What changes:
- Diagnosis only for the APK delta (no encoder source/build-behavior change):
  the delta is incremental-packaging padding in the encoder-rebuilt github
  APKs, not LAME content (see DOCS_DELTA.md for the byte-exact accounting).
- One packaging-hygiene source fix: lib-encoder-lame/.gitignore covering the
  AGP/CMake .cxx/ intermediates (and build/) so generated native intermediates
  can no longer be staged by a blanket `git add -A` after a native assembly.
