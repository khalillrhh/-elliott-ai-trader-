from uuid import uuid4
from datetime import datetime, timezone
PENDING = {}

def request(action: str, details: dict):
    token = str(uuid4())
    PENDING[token] = {"action": action, "details": details,
                      "created": datetime.now(timezone.utc).isoformat(), "status": "pending"}
    return {"approval_id": token, "status": "pending", "action": action, "details": details}

def decide(token: str, approved: bool):
    item = PENDING.get(token)
    if not item:
        raise KeyError("Approval request not found.")
    item["status"] = "approved" if approved else "rejected"
    return item
