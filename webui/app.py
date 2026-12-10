from fastapi import FastAPI, HTTPException, UploadFile, File
from fastapi.responses import HTMLResponse
from pydantic import BaseModel
from pathlib import Path
import uuid

from core.config import WORKSPACE, MAX_UPLOAD_MB
from models.ollama import list_models
from agents.orchestrator import answer_task
from research.web_search import search_web
from video.pipeline import inspect_video, transcribe_audio, analyze_frames_with_ollama
from memory.feedback import record, propose_improvements
from desktop.actions import list_workspace, create_folder, write_text, open_workspace_folder
from desktop.approval import request as request_approval, decide

app = FastAPI(title="Personal AI Agent OS", version="0.3")

class TaskIn(BaseModel):
    task: str
    agent: str | None = None
    model: str | None = None

class FeedbackIn(BaseModel):
    task: str
    agent: str
    rating: str
    notes: str = ""

class FolderIn(BaseModel):
    path: str

class WriteIn(BaseModel):
    path: str
    text: str

class ApprovalIn(BaseModel):
    approval_id: str
    approved: bool

@app.get("/", response_class=HTMLResponse)
def home():
    return HTML

@app.get("/api/models")
def models():
    return {"ollama_models": list_models()}

@app.post("/api/task")
def task(data: TaskIn):
    if not data.task.strip():
        raise HTTPException(400, "Task cannot be empty.")
    return answer_task(data.task, data.agent, model=data.model)

@app.post("/api/research")
def research(data: TaskIn):
    return search_web(data.task)

@app.post("/api/research/analyze")
def research_analyze(data: TaskIn):
    results = search_web(data.task)
    if not results.get("ok"):
        return results
    context = "\\n".join(
        f"Source: {x.get('title')}\\nURL: {x.get('url')}\\nSnippet: {x.get('snippet')}"
        for x in results.get("results", [])
    )
    answer = answer_task(
        "Research this question using only the supplied search results; cite URLs and identify gaps: " + data.task,
        agent="research", context=context, model=data.model
    )
    return {"sources": results.get("results", []), "analysis": answer}

@app.post("/api/video")
async def video(file: UploadFile = File(...), model: str = ""):
    if not file.filename:
        raise HTTPException(400, "Missing filename.")
    suffix = Path(file.filename).suffix.lower()
    if suffix not in {".mp4", ".mov", ".mkv", ".webm", ".avi", ".m4v"}:
        raise HTTPException(400, "Unsupported video extension.")
    dest_dir = WORKSPACE / "videos" / uuid.uuid4().hex
    dest_dir.mkdir(parents=True, exist_ok=True)
    dest = dest_dir / ("upload" + suffix)
    size = 0
    with dest.open("wb") as out:
        while chunk := await file.read(1024 * 1024):
            size += len(chunk)
            if size > MAX_UPLOAD_MB * 1024 * 1024:
                dest.unlink(missing_ok=True)
                raise HTTPException(413, "Video exceeds upload limit.")
            out.write(chunk)
    try:
        result = inspect_video(str(dest), str(dest_dir / "analysis"))
        transcript = ""
        if result.get("audio"):
            result["transcription"] = transcribe_audio(result["audio"], "base")
            if result["transcription"].get("ok"):
                transcript = result["transcription"].get("text", "")
        if result.get("ok") and result.get("frames") and model:
            try:
                result["semantic_analysis"] = analyze_frames_with_ollama(result["frames"], model, transcript)
            except Exception as model_error:
                result["semantic_analysis"] = {"ok": False, "error": str(model_error)}
        else:
            result["semantic_analysis"] = {
                "ok": False,
                "error": "Frames extracted. Choose an installed vision-capable Ollama model for visual understanding."
            }
        result["saved_video"] = str(dest)
        return result
    except Exception as e:
        raise HTTPException(500, str(e))

@app.post("/api/feedback")
def feedback(data: FeedbackIn):
    return record(data.task, data.agent, data.rating, data.notes)

@app.get("/api/improvements")
def improvements():
    return propose_improvements()

@app.get("/api/workspace")
def workspace():
    return {"items": list_workspace()}

@app.post("/api/desktop/create-folder")
def desktop_create(data: FolderIn):
    try:
        return {"created": create_folder(data.path)}
    except Exception as e:
        raise HTTPException(400, str(e))

@app.post("/api/desktop/write-text")
def desktop_write(data: WriteIn):
    try:
        return {"written": write_text(data.path, data.text)}
    except Exception as e:
        raise HTTPException(400, str(e))

@app.post("/api/desktop/open-folder")
def desktop_open(data: FolderIn):
    try:
        return {"opened": open_workspace_folder(data.path)}
    except Exception as e:
        raise HTTPException(400, str(e))

@app.post("/api/desktop/request-open-app")
def request_open_app(data: FolderIn):
    app_name = data.path.strip().lower()
    allowed = {"notepad", "calculator", "explorer"}
    if app_name not in allowed:
        raise HTTPException(400, "Allowed apps: notepad, calculator, explorer.")
    return request_approval("open_app", {"app": app_name})

@app.post("/api/approval")
def approval(data: ApprovalIn):
    try:
        item = decide(data.approval_id, data.approved)
        if data.approved and item.get("action") == "open_app":
            import subprocess, os
            app_name = item["details"]["app"]
            commands = {
                "notepad": ["notepad.exe"],
                "calculator": ["calc.exe"],
                "explorer": ["explorer.exe", str(WORKSPACE)]
            }
            if os.name != "nt":
                raise HTTPException(400, "Windows apps are supported only on Windows.")
            subprocess.Popen(commands[app_name])
            item["execution"] = "started"
        return item
    except Exception as e:
        raise HTTPException(404, str(e))

HTML = r'''<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Personal AI Agent OS</title><style>
:root{color-scheme:dark}*{box-sizing:border-box}body{margin:0;background:#0d111b;color:#eef1f8;font:15px system-ui}
header{padding:22px 5vw;border-bottom:1px solid #ffffff22;display:flex;justify-content:space-between;align-items:center}
main{max-width:1050px;margin:auto;padding:26px 18px}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:14px}
.card{background:#171e2c;border:1px solid #ffffff20;border-radius:14px;padding:18px;margin-bottom:14px}
h1{font-size:1.25rem;margin:0}h2{font-size:1.05rem;margin-top:0;color:#b7c6ff}
textarea,input,select{width:100%;background:#0e1420;color:white;border:1px solid #ffffff35;border-radius:8px;padding:11px;margin:7px 0}
textarea{min-height:100px}button{background:#a8b7ff;color:#101626;border:0;padding:11px 16px;border-radius:8px;font-weight:700;cursor:pointer}
pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#0b1019;padding:12px;border-radius:8px;max-height:360px;overflow:auto}
small{color:#aab3c7}.wide{grid-column:1/-1}.status{color:#a7edc3}
</style></head><body>
<header><h1>PERSONAL AI AGENT OS <small>V0.3 · LOCAL</small></h1><span class="status">● localhost only</span></header>
<main><div class="grid">
<section class="card wide"><h2>Master Agent</h2><textarea id="task" placeholder="Talk or type in Darija, Arabic, French or English..."></textarea>
<select id="model"><option value="">Default / configured model</option></select>
<button onclick="runTask()">Run task</button><label><input type="checkbox" id="speakreply" checked style="width:auto"> Speak replies aloud</label><pre id="answer">Waiting for your task...</pre></section>
<section class="card wide"><h2>Voice Conversation · Darija / العربية</h2><p><small>Talk using your browser microphone. Speech recognition availability depends on the browser and device; spoken replies use the voices installed on your device.</small></p>
<select id="voicelang"><option value="ar-MA">Darija (Morocco)</option><option value="ar">Arabic</option><option value="fr-FR">French</option><option value="en-US">English</option></select>
<button onclick="enableNotifications()">Enable notifications</button> <button onclick="startVoice()">🎙 Start speaking</button> <button onclick="stopVoice()">Stop</button> <button onclick="speakLast()">🔊 Repeat last answer</button><pre id="voiceout">Voice conversation is ready.</pre></section>
<section class="card"><h2>Deep Web Research</h2><input id="query" placeholder="What should I research?"><button onclick="research()">Search web</button><button onclick="researchAnalyze()">Analyze sources with AI</button><pre id="research">Search results will appear here.</pre></section>
<section class="card"><h2>Video Understanding</h2><input type="file" id="video" accept="video/*"><select id="visionmodel"><option value="">No vision model selected</option></select><button onclick="video()">Analyze video</button><pre id="videoout">Upload a video. FFmpeg is required; transcription is optional.</pre></section>
<section class="card"><h2>Desktop Workspace</h2><button onclick="loadFiles()">List workspace</button><pre id="files">Workspace items...</pre><input id="folder" placeholder="New folder name"><button onclick="makeFolder()">Create folder</button><select id="appname"><option>notepad</option><option>calculator</option><option>explorer</option></select><button onclick="requestApp()">Request to open app (approval required)</button></section>
<section class="card"><h2>Learning & Feedback</h2><select id="rating"><option value="good">Good</option><option value="great">Great</option><option value="needs_work">Needs work</option><option value="bad">Bad</option></select><input id="feedbacktask" placeholder="Task to rate"><input id="feedbackagent" placeholder="Agent name"><input id="notes" placeholder="What should improve?"><button onclick="saveFeedback()">Save feedback</button><button onclick="improve()">Review improvements</button><pre id="learn">Feedback history...</pre></section>
</div></main>
<script>
async function post(url,data){let r=await fetch(url,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(data)});let j=await r.json();if(!r.ok)throw Error(j.detail||JSON.stringify(j));return j}
async function runTask(){let o=document.getElementById('answer');o.textContent='Working...';try{let j=await post('/api/task',{task:document.getElementById('task').value,model:document.getElementById('model').value||null});o.textContent=JSON.stringify(j,null,2);notifyUser('Agent task completed','Your request has a response.');}catch(e){o.textContent=e.message;notifyUser('Agent task failed',e.message)}}
async function research(){let o=document.getElementById('research');o.textContent='Searching...';try{let j=await post('/api/research',{task:document.getElementById('query').value});o.textContent=JSON.stringify(j,null,2)}catch(e){o.textContent=e.message}}
async function researchAnalyze(){let o=document.getElementById('research');o.textContent='Searching and analyzing...';try{let j=await post('/api/research/analyze',{task:document.getElementById('query').value,model:document.getElementById('model').value||null});o.textContent=JSON.stringify(j,null,2)}catch(e){o.textContent=e.message}}
async function video(){let f=document.getElementById('video').files[0];if(!f)return;let d=new FormData();d.append('file',f);d.append('model',document.getElementById('visionmodel').value);let o=document.getElementById('videoout');o.textContent='Processing...';try{let r=await fetch('/api/video',{method:'POST',body:d});let j=await r.json();o.textContent=JSON.stringify(j,null,2)}catch(e){o.textContent=e.message}}
async function loadFiles(){document.getElementById('files').textContent=JSON.stringify(await (await fetch('/api/workspace')).json(),null,2)}
async function makeFolder(){try{let j=await post('/api/desktop/create-folder',{path:document.getElementById('folder').value});document.getElementById('files').textContent=JSON.stringify(j,null,2)}catch(e){alert(e.message)}}
async function requestApp(){try{let j=await post('/api/desktop/request-open-app',{path:document.getElementById('appname').value});if(confirm('Approve opening '+j.details.app+'?')){let done=await post('/api/approval',{approval_id:j.approval_id,approved:true});alert(JSON.stringify(done))}else{await post('/api/approval',{approval_id:j.approval_id,approved:false})}}catch(e){alert(e.message)}}
async function saveFeedback(){try{let j=await post('/api/feedback',{task:document.getElementById('feedbacktask').value,agent:document.getElementById('feedbackagent').value,rating:document.getElementById('rating').value,notes:document.getElementById('notes').value});document.getElementById('learn').textContent=JSON.stringify(j,null,2)}catch(e){alert(e.message)}}
async function improve(){document.getElementById('learn').textContent=JSON.stringify(await (await fetch('/api/improvements')).json(),null,2)}
function enableNotifications(){if(!('Notification' in window)){alert('Notifications are not supported in this browser.');return;}Notification.requestPermission().then(p=>alert('Notification permission: '+p));}\nfunction notifyUser(title,body){if('Notification' in window&&Notification.permission==='granted'){new Notification(title,{body});}}\nlet recognition=null,lastSpoken='',voiceLoop=false;
function speakText(text){if(!document.getElementById('speakreply').checked||!('speechSynthesis' in window)){if(voiceLoop&&recognition){try{recognition.start()}catch(e){}}return;}window.speechSynthesis.cancel();let u=new SpeechSynthesisUtterance(text);u.lang=document.getElementById('voicelang').value;u.rate=0.96;u.onend=()=>{if(voiceLoop&&recognition){try{recognition.start()}catch(e){}}};window.speechSynthesis.speak(u);}
function speakLast(){if(lastSpoken)speakText(lastSpoken)}
function startVoice(){voiceLoop=true;const SR=window.SpeechRecognition||window.webkitSpeechRecognition;if(!SR){document.getElementById('voiceout').textContent='Speech recognition is not supported in this browser. Try Chrome on Android or use text input.';return;}if(recognition)recognition.stop();recognition=new SR();recognition.lang=document.getElementById('voicelang').value;recognition.continuous=false;recognition.interimResults=true;recognition.onresult=async e=>{let text='';for(let i=e.resultIndex;i<e.results.length;i++)text+=e.results[i][0].transcript;if(e.results[e.results.length-1].isFinal){document.getElementById('voiceout').textContent='You: '+text+'\\nThinking...';document.getElementById('task').value=text;try{let j=await post('/api/task',{task:text,model:document.getElementById('model').value||null});lastSpoken=j.answer||JSON.stringify(j);document.getElementById('voiceout').textContent='You: '+text+'\\n\\nAgent: '+lastSpoken;speakText(lastSpoken)}catch(err){document.getElementById('voiceout').textContent=err.message}}else{document.getElementById('voiceout').textContent='Hearing: '+text;}};recognition.onerror=e=>{document.getElementById('voiceout').textContent='Microphone / speech error: '+e.error+'. Check microphone permission and browser support.'};recognition.start();document.getElementById('voiceout').textContent='Listening... speak now.';}
function stopVoice(){voiceLoop=false;if(recognition)recognition.stop();if('speechSynthesis' in window)window.speechSynthesis.cancel();document.getElementById('voiceout').textContent='Voice session stopped.';}
(async()=>{try{let j=await (await fetch('/api/models')).json();for(let m of j.ollama_models){for(let id of ['model','visionmodel']){let o=document.createElement('option');o.value=m;o.textContent=m;document.getElementById(id).appendChild(o)}}}catch(e){}})();
</script></body></html>'''
