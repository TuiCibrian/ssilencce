# Proposal — docs-fixwave-final9

## Why

The final run-9 fixers (`fixer-queue-scroll9`, `fixer-translate9b`, `fixer-list-scroll9` and
`fixer-fgs-triage9`) are integrated and compile-green, but their documented behavior still lags
the maintained docs. `fixer-queue-reorder9` needs no doc edit. The fix-wave QA plans also still
name a non-exported launcher activity, do not require a docked IME, and imply that every FIX-3
session shuts the AVD down.

## What changes

- Apply only the truthful maintained-doc outcomes of the four fixer deltas: queue search pending
  restore, numeric-marker sentence-terminated translation with duplicate-segment repair, quick
  search decorated-top offset, and the media-button foreground-start handshake.
- Correct the QA plans to the package-manager launcher alias
  `com.ssilencce.debug/com.ssilencce.activities.MainActivity`, require a docked Gboard/IME with
  the existing emulator-only recovery pointer, and keep partial FIX-3 sessions silent/running.
- Keep the USER CHECKS screenshot names unchecked/pending and preserve all failed QA findings
  and history.
- Verify the existing export helper metadata: no QA `.apk`/`.aab` is tracked or staged, and add
  an artifact exclusion only if one appears. No script churn otherwise; `-ValidateOnly` only, no
  final export.

No app/source, version, test, README, metadata, integration or git-history change. No ADR.
