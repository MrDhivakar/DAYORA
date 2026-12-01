# DAYORA

**Your Life, Your Story.**

DAYORA is an offline-first, privacy-first personal diary for Android. Your entries, photos, videos and voice notes stay on your device. No account. No server. No tracking.

## Features
- Master password + PIN + pattern + biometric unlock
- Daily diary with rich text, tags, favourites, drafts
- Mood tracker and mood calendar
- Photo, video and voice note attachments
- Life calendar, On This Day, Memory Timeline
- Export: PDF, DOCX, TXT, JSON, CSV, ZIP (AES-256)
- Restore from DAYORA ZIP with preview and duplicate protection
- Light / dark / system theme
- SQLCipher-encrypted database and Keystore-protected keys

## Build
```bash
./gradlew assembleDebug

## Design
DAYORA uses an "Ink & Gold" design language: warm paper surfaces, deep navy ink, a single gold accent and serif headlines.
Main screens (Home, Diary, Calendar, Mood) live behind a bottom navigation bar; everything else is one tap away.

## Project layout
All source lives in `app/src/main/java/online/dhiva404/dayora/` (core, data, database, security, media, export, backup, ui, features).
