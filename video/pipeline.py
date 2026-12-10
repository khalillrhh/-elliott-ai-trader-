from pathlib import Path
import subprocess, shutil, math
from core.config import MAX_VIDEO_FRAMES, OLLAMA_URL

def inspect_video(video_path: str, output_dir: str):
    src = Path(video_path).resolve()
    out = Path(output_dir).resolve()
    out.mkdir(parents=True, exist_ok=True)
    if not src.is_file():
        raise FileNotFoundError("Video file not found.")
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        return {"ok": False, "error": "FFmpeg not found. Install FFmpeg and restart the app.", "frames": [], "audio": None}
    ffprobe = shutil.which("ffprobe")
    duration = 0.0
    if ffprobe:
        p = subprocess.run([ffprobe, "-v", "error", "-show_entries", "format=duration",
                            "-of", "default=noprint_wrappers=1:nokey=1", str(src)],
                           capture_output=True, text=True, timeout=30)
        try:
            duration = float(p.stdout.strip())
        except Exception:
            duration = 0.0
    frame_dir = out / "frames"
    frame_dir.mkdir(exist_ok=True)
    frames = []
    if duration > 0:
        count = min(MAX_VIDEO_FRAMES, max(1, int(math.ceil(duration / 60))))
        for i in range(count):
            at = duration * (i + 0.5) / count
            target = frame_dir / f"frame_{i+1:02d}.jpg"
            subprocess.run([ffmpeg, "-y", "-ss", str(at), "-i", str(src), "-frames:v", "1",
                            "-vf", "scale='min(960,iw)':-2", str(target)],
                           capture_output=True, timeout=45, check=True)
            frames.append(str(target))
    audio = out / "audio.wav"
    subprocess.run([ffmpeg, "-y", "-i", str(src), "-vn", "-ac", "1", "-ar", "16000",
                    str(audio)], capture_output=True, timeout=180, check=True)
    return {"ok": True, "duration_seconds": duration, "frames": frames,
            "audio": str(audio) if audio.exists() else None,
            "note": "Frames and audio extracted. Semantic video understanding needs a vision model; transcription is optional."}

def transcribe_audio(audio_path: str, model_size: str = "base"):
    try:
        from faster_whisper import WhisperModel
    except Exception:
        return {"ok": False, "error": "Optional dependency missing: pip install faster-whisper"}
    model = WhisperModel(model_size, device="cpu", compute_type="int8")
    segments, info = model.transcribe(audio_path, beam_size=3, vad_filter=True)
    text = "\n".join(f"[{s.start:.1f}-{s.end:.1f}] {s.text.strip()}" for s in segments)
    return {"ok": True, "language": info.language, "text": text}

def analyze_frames_with_ollama(frame_paths, model: str, transcript: str = ""):
    """Send sampled frames to a local Ollama vision-language model."""
    import base64, requests
    if not model:
        return {"ok": False, "error": "Select an installed vision-capable Ollama model."}
    images = []
    for path in frame_paths[:MAX_VIDEO_FRAMES]:
        with open(path, "rb") as f:
            images.append(base64.b64encode(f.read()).decode("ascii"))
    prompt = (
        "Analyze this sampled video sequence. Describe visible events, on-screen text, key concepts "
        "and uncertainties. Do not invent unseen details. Compare with transcript if provided.\n\n"
        f"TRANSCRIPT:\n{transcript or '(no transcript available)'}"
    )
    payload = {"model": model, "messages": [{"role": "user", "content": prompt, "images": images}], "stream": False}
    response = requests.post(f"{OLLAMA_URL}/api/chat", json=payload, timeout=300)
    response.raise_for_status()
    return {"ok": True, "model": model, "analysis": response.json().get("message", {}).get("content", "")}
