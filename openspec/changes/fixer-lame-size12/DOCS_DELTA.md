# DOCS_DELTA — fixer-lame-size12 (run 12 LAME APK-size diagnosis)

## Verdict (evidence, not speculation)

The measured APK growth is **not** LAME content and **not** a source/build defect
in `lib-encoder-lame`. The encoder-rebuilt github APKs were produced by updating
the previous on-disk APKs **in place** (AGP apkzlib `ZFile` update path): unchanged
entries keep their previous absolute offsets, freed space is filled with spare
dummy local-file-header padding entries, and changed entries are appended at EOF.
A fresh build in a clean output directory will not contain this padding. No
encoder source, CMake, bridge, transcoder, dependency, ABI or 16 KB-alignment
change was needed — and none was made.

Separate proven packaging-hygiene correction (only source change in this brief):
`lib-encoder-lame/.gitignore` covering `/.cxx/` and `/build/`, because the root
`.gitignore` has `build/` and `.externalNativeBuild` but no `.cxx/` rule, so a
blanket `git add -A` after a native assembly staged CMake intermediates
(ninja logs, `android_gradle_build.json`, prefab metadata). Coordinator: unstage
only the generated `lib-encoder-lame/.cxx/` paths in the integration index after
this ignore integrates; do not delete parent files from this worker.

## Byte-exact accounting (pinned arm64 APK + integration outputs, read-only)

Contracts-only tree `1c43db5a…` → encoder tree `40dc384f…` diff is only:
`lib-encoder-lame/**`, `settings.gradle.kts` include, github/fdroid
`project(":lib-encoder-lame")` wiring, `LameMp3Transcoder.kt`, 11-line
`DownloadsKoinModule.kt` change. Nothing else.

Content delta, encoder github APK minus fresh playstore APK of the same tree
(playstore excludes LAME; its content is identical in both trees), is **exactly**
`libssilencce-lame.so` + compressed-dex delta (22,810 B) for every ABI:

| ABI | Base file (B) | After file (B) | File Δ (B) | LAME .so (B) | Content Δ vs playstore (=LAME+22,810) | ZIP padding gaps in after-APK (B) |
|---|---|---|---|---|---|---|
| arm64-v8a | 66,242,802 | 82,610,842 | +16,368,040 | 1,492,208 | 1,515,018 | 15,333,892 |
| armeabi-v7a | 60,540,300 | 72,156,982 | +11,616,682 | 1,163,624 | 1,186,434 | 10,911,995 |
| x86 | 67,516,568 | 84,785,722 | +17,269,154 | 1,252,808 | 1,275,618 | 16,466,719 |
| x86_64 | 67,679,355 | 85,063,200 | +17,383,845 | 1,436,328 | 1,459,138 | 16,408,175 |
| universal | 124,008,724 | 141,392,805 | +17,384,081 | 5,344,968 (Σ4) | 5,367,778 | 12,459,631 |

File Δ ≈ content Δ + padding gaps + ≤~50 KB entry-header/CD growth. Examples:
arm64 after-vs-playstore = 16,861,056 = 1,515,018 + 15,333,892 + 12,146;
universal = 17,877,097 = 5,367,778 + 12,459,631 + 49,688. Universal Δ ≈ x86_64 Δ
because the dominant term is counted once (dex/lib-block padding), not per-ABI —
incompatible with a per-ABI native-code explanation.

Padding identification (arm64 pinned APK): 4 gaps between physical entries,
largest 14,860,912 B after `lib/arm64-v8a/libtaglib.so` before
`assets/PublicSuffixDatabase.list`. Gap bytes are spare local-file-header entries
(version 0, method 0, name length 0, extra field 65,445 B of zeros; final entry
63,532 B) — 227 entries exactly fill the gap; no central-directory entries.
Smaller identical dex-region gaps precede `classes18.dex`/`classes4.dex`/
`classes7.dex`. Changed entries sit at EOF (`classes17.dex` +
`libtranslate_jni.so` in splits; `classes17.dex` + x86_64 `libtranslate_jni.so`
in universal). Unchanged entries keep byte-identical offsets vs the fresh
playstore build (e.g. `assets/PublicSuffixDatabase.list` @ 55,748,184 arm64,
113,512,944 universal, in both). Only the 20:04-rebuilt github outputs have gaps;
the 19:04 fdroid/playstore outputs of the same tree have zero gaps. AGP 9.3.1
`apkzlib` `ZFile` provides exactly this in-place update machinery
(`openReadWrite`/`update`, `FileUseMap.makeFree/locateFree`, `PositionHint`,
`coverEmptySpaceUsingExtraField`).

Baseline note: contracts-github file minus fresh-playstore file is a constant
493,016 B for every ABI incl. universal. Total github-vs-playstore compressed
dex difference is only 22,810 B, so ≥470 KB of that constant is likewise
overhead/padding in the (unpinned — sizes only in RUN12_LAME_BASE_APK_SIZES.json)
contracts github APK, consistent with an earlier in-place rebuild; its internal
split cannot be inventoried and is not claimed.

ELF check: every `LOAD` segment `p_align = 16384` for libssilencce-lame.so on all
4 ABIs (same as ffmpeg/taglib/translate); all stored `.so` data starts are
16,384-aligned in the APK, pre-existing behavior also seen in playstore.
Resolved dependency graph (gate log): `project :lib-encoder-lame` present in
github/fdroid debug+release runtime/compile classpaths, **zero** hits under any
playstore configuration. Flavor isolation intact. (The 19:04 fdroid APKs lack
LAME only because they predate encoder integration.)

Secondary observation, deliberately NOT changed: the from-source debug
`libssilencce-lame.so` is unstripped — arm64 LOAD data ends at 528,120 B of the
1,492,208 B file (~964 KB trailing symtab/debug sections), whereas the shipped
prebuilt libs are stripped (LOAD end ≈ EOF). Stripping would reduce the debug
contribution to ~0.53 MB arm64, but debug-symbol retention is normal AGP debug
behavior, release stripping is AGP-default, and this explains at most ~1 MB —
not the measured delta. Parent decision only; not a brief fix.

## Recommendation for parent (not run here; assembly was out of brief scope)

Delete `app/build/outputs/apk/github/debug/*.apk` (clean output dir) before the
measuring assembly. Expected fresh-build delta ≈ content Δ above (≈+1.52 MB
arm64, +5.37 MB universal) plus normal header-overhead differences — not
+16–17 MB. This worker did not run app assembly and claims no after-fix size.

## Verification actually run

- Shared 2-slot gate: `:app:dependencies` + `:app:compileGithubDebugKotlin` →
  BUILD SUCCESSFUL, exit 0 (log `fixer-lame-size12.log` in orchestra logs).
- ZIP/ELF inventories quoted above were computed read-only from the pinned APK
  and `_integration12` outputs. No device/app assembly/lint/test run.

## Docs bullets for docs-sync

- `docs/CODE_MAP.md` — under the `lib-encoder-lame` module entry add:
  "`lib-encoder-lame/.gitignore` excludes `/.cxx/` (AGP/CMake intermediates) and
  `/build/`; generated native intermediates must never be committed."
- `docs/FEATURES.md` — no change (no user-facing feature).
- `docs/MISSING_FEATURES.md` — no change.
- `AGENTS.md` — optional, in the `lib-encoder-lame` map sentence add
  "(with `.cxx/` git-ignored)"; no other change.
- `docs/agents/domain.md` — no change.
- ADR — none (no architectural decision; packaging hygiene + diagnosis only).

## Decisions

- Defaults/behavior unchanged: encoder, bridge, transcoder, ABIs, 16 KB
  alignment, JNI keep rules and github/fdroid-only isolation are untouched.
- Only source change is the new `lib-encoder-lame/.gitignore` requested by the
  parent finding; unstripped-debug-.so observation recorded, not acted on.
