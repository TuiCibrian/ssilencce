# PROGRESS — queue-drag-start-fw12e

- Source fix DONE + all three flavors compile green earlier (off-device work; see QA_REPORT/DOCS_DELTA). No source changes/audit/builds in this measurement-finish continuation.
- Retained lease: sole silent `ssilencce-mcp`; own fixed measurement APK already built earlier (`sha256 d28df328e3c7b7364e600060c2985ca4846e509a31a2bb4f3e3bcea364f57e81`, 14:32).
- Stopped only leftover own `run_after_cases.py` automation before touching the device; no qemu/shared server/others killed.
- Single registered device measurement executed: `nonactive-top` single-row handle pickup on fixed measurement APK, with numeric BEFORE/AFTER frame comparison against retained BEFORE frames. Outcome: **APP FAIL** (AFTER first compact frame +14 px from pointer; picked "Sub Two C" row not rendered from analysis frame 57 through cancel; BEFORE was -49 px constant). Detailed for separate fixer in QA_REPORT.md.
- Exact original baseline restored from untouched `baseline/app-data.tar` (sha256 `c1ff36ff...`); own fixtures removed; full tree/hash/ordered/logical/settings verification PASS; re-extracted raw DB after SQLite checks equal baseline; guest sync done; graceful helper stop `-KillEmulator` -> actual qemu/emulator exit after 20.9 s; adb empty; `.orchestra/DEVICE_RELEASED` written after exit.
- `STATUS` DONE; unexecuted required modes/variants listed honestly for final queue QA / known POCO injection checks in QA_REPORT.md.
