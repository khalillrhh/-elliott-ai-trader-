from pathlib import Path
import os, subprocess, sys
from core.config import WORKSPACE
from core.safety import safe_workspace_path

def list_workspace(relative=""):
    p = safe_workspace_path(relative)
    if not p.exists():
        return []
    return [{"name": x.name, "directory": x.is_dir()} for x in sorted(p.iterdir())]

def create_folder(relative):
    p = safe_workspace_path(relative)
    p.mkdir(parents=True, exist_ok=True)
    return str(p)

def write_text(relative, text):
    p = safe_workspace_path(relative)
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(text, encoding="utf-8")
    return str(p)

def open_workspace_folder(relative=""):
    p = safe_workspace_path(relative)
    p.mkdir(parents=True, exist_ok=True)
    if sys.platform == "win32":
        os.startfile(str(p))
    elif sys.platform == "darwin":
        subprocess.Popen(["open", str(p)])
    else:
        subprocess.Popen(["xdg-open", str(p)])
    return str(p)
