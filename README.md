# Personal AI Agent OS

A free-first, local-first personal AI workspace for research, video analysis, software creation, desktop tasks, and trading research.

## Current build: V0.3 Voice Preview

The downloadable project archive is delivered in the ChatGPT conversation as `personal_ai_agent_os_v0_3_voice.zip`. This repository is the source-control home for the project.

### Included in the V0.3 archive
- Local FastAPI dashboard bound to 127.0.0.1.
- Task router and specialist agent prompts.
- Ollama and OpenAI-compatible local model adapters.
- Web search using the optional `ddgs` package.
- Video frame/audio extraction through FFmpeg.
- Optional Faster-Whisper transcription.
- Optional video frame analysis through a vision-capable Ollama model.
- Browser voice input and spoken replies (Darija/Arabic language selection; recognition quality depends on browser support).
- Workspace-scoped file creation and folder operations.
- Approval-gated opening of Notepad, Calculator, and Explorer on Windows.
- Local feedback log and improvement proposals.
- Preserved Elliott Wave research prototype.

## Quick start (Windows)
1. Install Python 3.11+ and enable Add Python to PATH.
2. Extract the ZIP archive.
3. Run `START_WINDOWS.bat`.
4. Open http://127.0.0.1:8765

Optional:
- Install Ollama from https://ollama.com/download for local models.
- Install FFmpeg from https://ffmpeg.org/download.html for video extraction.
- Install optional transcription dependencies with `pip install -r requirements-video.txt`.

## Voice
Open the dashboard in a browser with microphone permission. Select Darija (Morocco) or Arabic, then Start speaking. The browser transcribes speech and sends text to the selected local model; speech synthesis reads the answer aloud. Browser support varies. This is not always-on listening and does not work while the browser is closed.

## Calls and alerts
This project does not place cellular calls. Real phone calls require a telephony provider, phone number, account, and usually paid minutes. Browser notifications can be added while the dashboard is active; reliable Android background push requires a native app or push service.

## Safety and limitations
- No broker order execution.
- No arbitrary shell execution or unrestricted remote desktop control.
- File operations are restricted to the project workspace.
- Destructive, account, financial, external-message, and publishing actions require explicit approval.
- Local models are free to run but consume hardware resources; exact speed and temperature depend on model size and GPU VRAM.
- Model weights have different licenses; verify before commercial use.
- "Open-weight", "open-source", and "free for every use" are not synonymous.

## Tests
`python -m unittest discover -s tests -v`

## Roadmap
V0.4: stronger Darija speech pipeline and voice turn-taking.
V0.5: permissioned desktop/browser automation and scheduled learning briefs.
V0.6: robust GitHub branch/diff/test/push workflow.
V1: multi-agent evaluation, durable memory, and optional Android companion app.
