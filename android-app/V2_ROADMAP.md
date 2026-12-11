# Personal Android AI Agent V2 — Product & Engineering Plan

## North-star
A reliable Darija-first assistant that understands the user's intent, asks a short clarification when needed, executes only supported actions, verifies the outcome, and reports honestly. Reliability and safety take priority over a long feature list.

## Fixed user settings
- App scope: selected apps only (explicit allowlist).
- Input: voice-first.
- Approval: routine actions may run after the user enables the service; sensitive actions require a separate, explicit confirmation.
- Language: Moroccan Darija by default; understand Arabic, French and mixed Darija/French.
- Accessibility service is visible, user-enabled, stoppable, and never hidden.

## V2 acceptance criteria
1. Never say an action succeeded unless Android reports success or the resulting screen/state is verified.
2. Unknown commands are clarified; no guessing or blind tapping.
3. Device-control actions run only in user-selected packages.
4. Password, PIN, OTP, seed phrase and private-key fields are never read or filled.
5. Sending, deleting, publishing, buying, paying, transferring, trading and withdrawing require a clear confirmation screen.
6. If the app does not expose accessible controls, say so and offer a safe alternative.
7. Voice errors, offline model errors, service-off states and app-not-allowlisted states have understandable Darija explanations.
8. Keep local chat history and user preferences on-device; provide a clear delete-history option.
9. Provide a visible stop control and a local action history.
10. Build APK in CI and test on a real Android phone before calling the release ready.

## 20 core improvements
1. Darija intent parser with Moroccan spelling variants and code-switching.
2. Context-aware follow-up: resolve "ديرها" only when the previous action is unambiguous.
3. Clarification dialogue with one short question at a time.
4. Speech transcript preview and edit-before-run option.
5. Voice activity state: listening, understanding, executing, verifying, done, failed.
6. Natural app picker showing installed app names/icons; save only user-selected apps.
7. Per-app permissions and immediate revoke.
8. Verified action results instead of optimistic success messages.
9. Screen-aware UI element discovery with safe text redaction.
10. Accessible-node click and scroll with gesture fallback only when the user explicitly requests it.
11. Safe text entry limited to non-password editable fields.
12. Multi-step task planner with visible steps and pause/cancel.
13. Sensitive-action confirmation showing the exact action, target and content.
14. Action log with timestamps, app name, result and undo guidance where possible.
15. One-tap emergency stop for ongoing automation.
16. Recovery after app closes, screen changes or accessibility service disconnects.
17. Offline-first local chat and clear model download/storage status.
18. Optional online search connector, clearly labelled when data leaves the phone.
19. Video, screenshot, PDF and image understanding with user-selected inputs.
20. Personal memory with user controls, editable preferences and correction feedback.

## 20 additional intelligent ideas
1. "Teach by example": user demonstrates a repetitive task once; agent drafts a reusable flow for review.
2. Personal command aliases, e.g. "وجد ليا القهوة" mapped to a user-approved routine.
3. Intent confidence meter; low confidence triggers a clarification rather than execution.
4. Darija speech adaptation dictionary for names, brands and common local expressions.
5. Conversation repair: agent repeats its understanding in one sentence before complex tasks.
6. Cross-app handoff planner that explains each app transition before starting.
7. Smart clipboard assistant with preview and confirmation before pasting into another app.
8. Notification summarizer that hides OTPs and sensitive notification content by default.
9. Focus mode that silences selected app notifications on a schedule, with user approval.
10. Scam and phishing warning for suspicious links/messages, without automatically opening them.
11. Form-filling assistant that previews every field and excludes sensitive fields.
12. Screenshot-based visual guide when accessibility nodes are unavailable; no blind automatic taps.
13. Task checkpointing so long tasks can pause and resume safely.
14. "Why did you do that?" explanation for every action and the command that triggered it.
15. Personal glossary that learns preferred Darija words for app labels and contacts without harvesting contacts.
16. Local document vault with explicit file selection, indexing and delete controls.
17. Meeting/voice-note summarizer with speaker labels only when supported and consented.
18. Routine reminder suggestions based on user-entered routines, never covert monitoring.
19. Accessibility diagnostics that explain which app screens expose controls and which do not.
20. Optional read-only finance dashboard and paper-trading research mode; no autonomous real-money trades.

## Design direction
- Premium dark interface with deep navy/graphite surfaces, restrained electric-blue/violet accents, readable contrast and generous spacing.
- One obvious microphone action, one text fallback, and a calm live status indicator.
- Chat bubbles with clear user/assistant distinction; compact cards for tasks and confirmations.
- Arabic RTL layout, large touch targets, dynamic type, reduced-motion support and accessible labels.
- Avoid visual clutter, excessive gradients, tiny text and fake "online" indicators.
- Inspiration: modern AI chat products, not a pixel-copy of Grok or another brand.

## Architecture
- UI layer: Compose, RTL, accessible design tokens and voice-first interaction.
- Conversation layer: local conversation state + Darija normalizer + clarification policy.
- Intent layer: structured action plan (intent, app, target, text, risk level, confidence).
- Policy layer: selected-app allowlist + sensitive-action approval + field redaction.
- Execution layer: AccessibilityService for visible UI actions; Android intents for app launch.
- Verification layer: inspect safe visible UI state after action; never infer success from dispatch alone.
- Audit layer: local action log, stop switch and user-controlled retention.
- Model layer: small on-device model for offline help; optional stronger model only after clear user consent and privacy notice.

## Known limits
- A 0.5B local model is not expected to understand all Darija or reliably plan complex tasks. The app must use deterministic command routing and clarification as a safety net, and evaluate larger models only against device RAM, speed, battery and storage.
- Android Accessibility cannot control every app or protected screen. Apps may expose no accessible nodes, use secure windows, or block automation.
- Voice recognition and Arabic text-to-speech availability depend on the Android speech services installed on the phone.
- No background always-listening claim until a compliant, battery-aware, user-visible foreground design is implemented and tested.
- No real-money trading, payments, withdrawals or account-security bypass.

## Current V2 implementation status
- Existing MVP has local model download/chat, Android speech recognizer integration, TTS, allowlist storage and an AccessibilityService bridge.
- V2 adds a conservative Darija/French command router and clarification for ambiguous supported device commands.
- Remaining: app picker UI, robust multi-step planner, verification snapshots, sensitive-action connectors, action history, stop control, visual redesign, device testing and model-quality evaluation.
