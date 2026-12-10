from pathlib import Path
import json
from datetime import datetime, timezone
from core.config import WORKSPACE

LOG = WORKSPACE / "agent_feedback.jsonl"

def record(task: str, agent: str, rating: str, notes: str = ""):
    LOG.parent.mkdir(parents=True, exist_ok=True)
    row = {"time": datetime.now(timezone.utc).isoformat(), "task": task,
           "agent": agent, "rating": rating, "notes": notes}
    with LOG.open("a", encoding="utf-8") as f:
        f.write(json.dumps(row, ensure_ascii=False) + "\n")
    return row

def propose_improvements():
    if not LOG.exists():
        return "No feedback recorded yet. Complete tasks and submit ratings first."
    rows = [json.loads(x) for x in LOG.read_text(encoding="utf-8").splitlines() if x.strip()]
    poor = [r for r in rows if r.get("rating") in {"bad", "needs_work", "1", "2"}]
    good = [r for r in rows if r.get("rating") in {"good", "great", "4", "5"}]
    return {
        "total_feedback": len(rows),
        "positive": len(good),
        "needs_work": len(poor),
        "proposal": "Review low-rated tasks, improve prompts/tests, and ask owner to approve code changes. Core code is never self-modified automatically."
    }
