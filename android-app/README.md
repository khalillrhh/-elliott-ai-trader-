# مساعدي الذكي — Android MVP with on-device AI

## AI engine
- Google LiteRT-LM Android runtime (0.16.1).
- Qwen2-0.5B-Instruct LiteRT-LM model, Apache-2.0.
- Model is downloaded by the user from Hugging Face into app-specific storage (about 647 MB); it is not bundled in the APK.
- After the first successful model download, text generation runs locally and does not send chat prompts to a server.
- CPU backend is selected for broad compatibility. Actual speed and Arabic/Darija quality depend on the handset; 0.5B is a compact model, not a frontier assistant.
- Download needs internet and roughly 1 GB of free space for model plus runtime overhead.

## App features in this build
- Arabic RTL chat interface and local chat history.
- Voice input via the Android speech recognizer (availability and offline behavior depend on installed speech services).
- Android text-to-speech for replies where Arabic voice data is installed.
- In-app model download progress and local AI initialization.

## Not implemented
- Web search, video understanding, app automation/accessibility service, background always-listening, wallet tracking, and trading.
- No seed phrases/private keys are requested or stored; no financial transactions are executed.

## Build
From this directory:
```bash
gradle :app:assembleDebug
```
APK:
`app/build/outputs/apk/debug/app-debug.apk`
