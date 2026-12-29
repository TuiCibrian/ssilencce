# Notification lifecycle and Musicolet-style system notification

## Why

The media notification currently appears as soon as the app opens (the restored queue is
prepared and a MediaController connects), even though the user is looking at the in-app player.
Users also expect playback to survive swiping the app away, and the default notification should
match the native HyperOS/Android 13+ media card that Musicolet produces.

## What Changes

- Suppress the media notification and foreground promotion while any in-app activity is visible;
  post/promote when the last activity stops and playback is active; remove the notification when
  the user returns. Foreground-start failures are handled through Media3's service listener.
- Keep playing when the app is swiped from recents (unless `stop_when_closed_from_recents` is on);
  if the app is closed while paused, stop the service and remove the notification. Closing from
  the notification keeps its existing stop + remove, keep-queue behavior.
- Make the System (Media3 `MediaStyle`) provider the default notification style with the button
  order favorite, previous, play/pause, next, close (favorite reflects state; close reuses the
  existing close command). Classic and the custom Small/Big styles remain selectable, and an
  untouched old default migrates without overriding explicit style choices.
