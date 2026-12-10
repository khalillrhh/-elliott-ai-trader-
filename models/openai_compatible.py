import requests
from core.config import LLM_BASE_URL, LLM_API_KEY, LLM_MODEL

def chat(prompt: str, system: str = "", model: str | None = None):
    chosen = model or LLM_MODEL
    if not chosen:
        raise RuntimeError("No model selected. Set PAO_LLM_MODEL or use Ollama model selection.")
    url = LLM_BASE_URL.rstrip("/") + "/chat/completions"
    headers = {"Authorization": f"Bearer {LLM_API_KEY}", "Content-Type": "application/json"}
    payload = {
        "model": chosen,
        "messages": ([{"role": "system", "content": system}] if system else []) +
                    [{"role": "user", "content": prompt}],
        "temperature": 0.2
    }
    r = requests.post(url, headers=headers, json=payload, timeout=240)
    r.raise_for_status()
    return r.json()["choices"][0]["message"]["content"]
