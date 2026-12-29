# ai-settings-r11 — AI lyrics settings

## Why

The cloud AI lyrics foundation (ai-core-r11) ships settings storage, encrypted keys and the
provider clients, but users have no way to configure a provider, enter a key, consent to sending
their audio/lyrics to a host, or check that a connection works. Correction also needs to work with
providers that reject `temperature` and `response_format` (Claude), which ai-core-r11 still sent
`temperature: 0` to.

## What Changes

- Add a **Settings > Lyrics > AI lyrics** entry (searchable from settings search) and a Compose
  screen with Aurora modal/sheet components:
  - enable switch (off by default) with a single consent dialog naming the real host(s); consent
    is stored per host and asked again whenever the active host set changes;
  - transcription preset picker (Groq default, OpenAI, Custom) with the OpenAI `whisper-1`
    retirement/unsynced note, editable base URL, model and language fields;
  - correction section (off by default) with editable base URL/model, Claude correction preset,
    "use transcription key" switch, separate correction key support and its own test;
  - masked API key inputs with no autofill/suggestions, never prefilled, `FLAG_SECURE` while a key
    field is focused, and a "Key saved" state with Replace and Remove;
  - "Test connection" using `GET {base}/models` (no audio upload) with typed error messages;
  - 48 dp targets, TalkBack labels and IME-safe scrolling.
- Add `AiConnectionTester` (Koin) for the free `GET {base}/models` check.
- Fix `CorrectionClient` to send neither `temperature` nor `response_format` (JSON is requested in
  the prompt and validated as before), and add the Claude defaults constants.
- Add consent host storage in `Preferences`.

## Out of scope

- The transcription action in the lyrics UI (owned by the transcription follow-up brief).
- Room schema changes, version changes, tests, non-English strings.
