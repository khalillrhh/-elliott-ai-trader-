# Android Companion — implementation plan

This document defines the Android-first path for Personal AI Agent OS.

## Target experience
- Native Android application; no Termux commands for the user.
- Darija-first voice input and spoken replies.
- Optional on-device small language model through llama.cpp / GGUF.
- Optional online research provider, clearly labelled when used.
- User-approved Android Accessibility integration for interacting with other apps.
- Visible foreground notification whenever long-running listening or automation is active.
- Watch-only crypto wallet monitoring and paper-copy-trading first.

## Permission and financial safety rules
- Never request, collect, transmit, or store seed phrases or private keys.
- Wallet tracking uses public addresses only.
- Paper trading is the default. Live trading stays disabled until separately configured.
- Every live order, swap, transfer, purchase, withdrawal, or account change requires a fresh user confirmation showing asset, chain, amount, destination, fees, and slippage.
- Never bypass 2FA, CAPTCHAs, app locks, or operating-system permission prompts.
- Accessibility permission is optional, user-enabled in Android Settings, and limited to user-requested tasks.
- The app must provide a visible Stop control and an audit log.

## Staged delivery
1. Android app shell: onboarding, Darija chat UI, voice input/output, task history, permission status.
2. Local inference: integrate a compatible Android llama.cpp runtime; let the user select/download a model after checking available storage and RAM.
3. Android actions: explicit Accessibility opt-in, allowlisted app actions, confirmation for sensitive actions, and stop switch.
4. Wallet watch: public-address monitoring, transaction parsing, alerts, and risk flags. Start with Solana watch-only.
5. Paper copy trading: simulate entries/exits, fees, slippage, latency, drawdown, and compare results against a baseline.
6. Live execution: separate opt-in only, never enabled by default, with per-trade approval and strict limits.

## Hardware and Android constraints
- Model size and speed depend on phone RAM, chipset, thermal limits, and available storage.
- Android restricts background microphone and foreground-service starts. The app must be user-started and visibly active for ongoing voice features.
- No promise of always-on hotword listening, uninterrupted 24/7 execution, or profitable trading.
- Build and test a signed APK before asking the user to install it. Do not describe source code as an installed app.

## User setup required before APK handoff
- Confirm exact phone RAM and free storage.
- Confirm Android version.
- Choose which apps may be controlled.
- Confirm whether wallet tracking should start with Solana only (recommended for first test).
