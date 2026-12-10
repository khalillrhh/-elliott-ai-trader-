#!/data/data/com.termux/files/usr/bin/bash
set -e
cd "$(dirname "$0")"
pkg update -y
pkg install python -y
python -m pip install -r requirements.txt
python -m uvicorn webui.app:app --host 127.0.0.1 --port 8765
