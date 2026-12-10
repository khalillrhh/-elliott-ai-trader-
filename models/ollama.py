import requests
from core.config import OLLAMA_URL

def list_models():
    try:
        r = requests.get(f"{OLLAMA_URL}/api/tags", timeout=4)
        r.raise_for_status()
        return [m.get("name") for m in r.json().get("models", [])]
    except Exception:
        return []

def generate(prompt: str, model: str, system: str = ""):
    if not model:
        raise RuntimeError("Select an installed local model first.")
    payload = {"model": model, "prompt": prompt, "system": system, "stream": False}
    r = requests.post(f"{OLLAMA_URL}/api/generate", json=payload, timeout=240)
    r.raise_for_status()
    return r.json().get("response", "")
