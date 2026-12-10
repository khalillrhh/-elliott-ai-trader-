from pathlib import Path
from core.config import WORKSPACE

def safe_workspace_path(relative: str) -> Path:
    candidate = (WORKSPACE / relative).resolve()
    if candidate != WORKSPACE and WORKSPACE not in candidate.parents:
        raise ValueError("Path is outside the allowed workspace.")
    return candidate

def action_needs_approval(action: str) -> bool:
    return action not in {"workspace_list", "workspace_create_folder", "workspace_write_text"}
