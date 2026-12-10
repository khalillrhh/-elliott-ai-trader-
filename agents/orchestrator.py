from agents.router import route
from agents.prompts import SYSTEM
from models.openai_compatible import chat

def answer_task(task: str, agent: str | None = None, context: str = "", model: str | None = None):
    selected = agent or route(task)
    prompt = f"Specialist role: {selected}\nUser task: {task}\nAvailable evidence/context:\n{context or '(none)'}\n\nGive a useful answer and a practical next action. State limitations."
    try:
        result = chat(prompt, system=SYSTEM, model=model)
        return {"agent": selected, "mode": "local_model", "answer": result}
    except Exception as e:
        return {
            "agent": selected,
            "mode": "template_fallback",
            "answer": f"Local model is not ready ({e}). The task has been routed to {selected}. Start Ollama or configure an OpenAI-compatible local server, then select an installed model."
        }
