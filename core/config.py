import os
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
WORKSPACE = (ROOT / "workspace").resolve()
OLLAMA_URL = os.getenv("PAO_OLLAMA_URL", "http://127.0.0.1:11434").rstrip("/")
LLM_BASE_URL = os.getenv("PAO_LLM_BASE_URL", "http://127.0.0.1:11434/v1").rstrip("/")
LLM_API_KEY = os.getenv("PAO_LLM_API_KEY", "local")
LLM_MODEL = os.getenv("PAO_LLM_MODEL", "")
MAX_VIDEO_FRAMES = max(1, min(int(os.getenv("PAO_MAX_VIDEO_FRAMES", "12")), 24))
MAX_UPLOAD_MB = 300
