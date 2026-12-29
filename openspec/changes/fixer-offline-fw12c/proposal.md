# fixer-offline-fw12c

## Why

Run-12 fw12c downloads QA (Case 4 observation) found that with connectivity off
and the WorkManager `CONNECTED` constraint unmet, after a first
`no_audio_stream` attempt the queue row stayed on `Downloading` (attempts=1,
Cancel only, no wait reason) for over two minutes in the same process. Only a
force-stop/relaunch plus Downloads reconciliation advanced the retry ladder to
`Failed`. The pipeline also ignores the WorkManager network constraint, so
offline jobs burn retry attempts instead of waiting for the network, and the UI
maps any persisted active stage to "Downloading..." even while the job is in
retry backoff or blocked by the Wi-Fi/network gate.

## What Changes

- Make the pipeline pump's backoff wake calculation read authoritative persisted
  rows instead of the asynchronously updated Room flow cache, removing the
  missed-wakeup race that left retry-waiting jobs stuck indefinitely.
- Gate job claims and idle calculation on the same network policy as the
  WorkManager constraint (`CONNECTED` / Wi-Fi-only `UNMETERED` policy) so
  offline jobs remain queued/waiting instead of retry-looping and exhausting
  attempts; network callbacks wake and re-host the pump when connectivity
  returns.
- Derive a non-persisted `DownloadWaitReason` (Network, Wifi, Retry, Paused) on
  the live `DownloadJob` feed from the persisted stage/error plus the live
  gate, preserving Room v12, persisted stages, progress and real attempt
  counting.
- Map waiting/retry/network rows truthfully in the Downloads queue and home
  progress strip ("Waiting for network", "Waiting for Wi-Fi", "Waiting to
  retry" with the localized failure reason, "Paused") and keep Cancel/Retry
  actions intact.
