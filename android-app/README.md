# مساعدي الذكي — Android AI Agent V2

## What this version is
A voice-first, Darija-oriented Android assistant prototype with optional on-device chat and a user-enabled AccessibilityService bridge. It is not yet a universal phone-control agent.

## Current capabilities in code
- Arabic RTL Compose chat and local chat history.
- Qwen2-0.5B LiteRT-LM model download and local inference path.
- Android speech-recognition intent configured for Moroccan Arabic (availability/offline support depends on installed speech services).
- Android text-to-speech where Arabic voice data is installed.
- Accessibility service declaration and selected-package allowlist.
- Conservative command routing for opening selected apps, back/home, scrolling, clicking visible accessible labels and typing into non-password editable fields.
- Ambiguous device commands ask for clarification rather than guessing.

## Safety
- User must enable Accessibility manually in Android Settings.
- Only packages in the selected allowlist can be acted on by the bridge.
- Password fields are blocked; users must never provide OTPs, PINs, seed phrases or private keys.
- Sensitive operations are not automatically executed. Confirmation UI alone does not make an unsupported action safe or implemented.
- Android apps may hide controls or use protected screens that Accessibility cannot operate.

## Not yet complete / not verified
- Friendly installed-app picker (current selection UI still uses package names).
- Full natural-language task planning and multi-step verification.
- Reliable universal Darija understanding (0.5B model limitations).
- Action audit history, global stop button, robust sensitive-operation handlers.
- Web search, video/document ingestion, wallet tracking or trading.
- Real-device QA. A successful CI build proves compilation only, not runtime functionality.

## Build
From this directory:
```bash
gradle :app:assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

See `V2_ROADMAP.md` for the full acceptance criteria and feature backlog.
