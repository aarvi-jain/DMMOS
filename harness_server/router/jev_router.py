"""
Jev Multi-Model Routing Engine
Enforces user configuration:
- Claude for Coding & Dev tasks
- Gemini for Writing & Creative tasks
- OpenAI GPT for General Chat, Ops & Orchestration
"""

import json
import os
import re
import urllib.request
from typing import Dict, Any, Optional, List, Tuple

ROUTING_TABLE = {
    "chat":     {"low": "chat.fast",     "high": "chat.deep"},
    "writing":  {"low": "writer.fast",   "high": "writer.deep"},
    "study":    {"low": "tutor.fast",    "high": "tutor.deep"},
    "dev":      {"low": "coder.fast",    "high": "coder.deep"},
    "research": {"low": "research.fast", "high": "research.swarm"},
    "ops":      {"low": "orchestrator",  "high": "orchestrator"}
}

MODEL_ROSTER = {
    "router":          "gemini-2.5-flash",
    "orchestrator":    "gpt-4o",
    "chat.fast":       "gpt-4o-mini",
    "chat.deep":       "gpt-4o",
    "writer.fast":     "gemini-2.5-flash",
    "writer.deep":     "gemini-2.5-pro",
    "tutor.fast":      "gemini-2.5-flash",
    "tutor.deep":      "gemini-2.5-pro",
    "coder.fast":      "claude-sonnet-5-5",
    "coder.deep":      "claude-sonnet-5-5",
    "research.fast":   "gemini-2.5-flash",
    "research.swarm":  "gemini-2.5-pro",
    "ops":             "gpt-4o"
}

DEV_KEYWORDS = [
    "code", "coding", "program", "programming", "c program", "python", "java", "javascript",
    "typescript", "rust", "golang", "c++", "c#", "html", "css", "sql", "bash", "powershell",
    "palindrome", "algorithm", "function", "def ", "class ", "int ", "char ",
    "pointer", "struct", "loop", "recursion", "binary search", "sorting",
    "debug", "bug", "compile", "script", "syntax", "api", "json", "endpoint"
]

CLASSIFIER_PROMPT = """You are Jev, the ultra-fast agent router.
Given a user request, classify it into JSON with these exact keys:
- "domain": one of ["chat", "writing", "study", "dev", "research", "ops"]
- "complexity": one of ["low", "high"]
- "needs_tools": list from ["gmail.draft", "gmail.send", "calendar.create", "web.search", "sandbox.exec"]
- "sensitivity": one of ["normal", "personal", "secret"]
- "confidence": float between 0.0 and 1.0

CRITICAL RULES:
- "dev" is for ANY programming, code, algorithms, scripts, functions, debugging, syntax, regardless of words like "write" or "create". "write a c program" is 100% "dev".
- "writing" is for creative writing: essays, blogs, stories, poems, summaries.
- "ops" is for emails, calendar events, reminders, workspace tasks.
- "chat" is for general knowledge, questions, advice, conversation.
- Return ONLY valid JSON, with no markdown fences.
"""

def extract_hard_rules(prompt: str) -> Optional[str]:
    """Step 1: Check for explicit model requests."""
    lower = prompt.lower()
    if any(k in lower for k in ["claude", "anthropic", "sonnet", "opus"]):
        return "claude-sonnet-5-5"
    if any(k in lower for k in ["gpt", "openai", "chatgpt", "gpt4", "gpt-4", "gpt 4", "4o"]):
        return "gpt-4o"
    if any(k in lower for k in ["gemini pro", "use pro"]):
        return "gemini-2.5-pro"
    if any(k in lower for k in ["gemini flash", "use flash", "gemini"]):
        return "gemini-2.5-flash"
    return None

def is_dev_request(prompt: str) -> bool:
    lower = prompt.lower()
    return any(k in lower for k in DEV_KEYWORDS)

def classify_request(prompt: str, gemini_api_key: str) -> Dict[str, Any]:
    """Step 2: Classify request using heuristics + Gemini Flash classifier."""
    lower = prompt.lower()
    needs_tools = []

    if any(k in lower for k in ["email", "mail", "gmail", "send to"]):
        needs_tools.extend(["gmail.draft", "gmail.send"])
    if any(k in lower for k in ["calendar", "schedule", "meeting", "reminder", "alarm"]):
        needs_tools.append("calendar.create")
    if any(k in lower for k in ["search", "who is", "latest news", "current price", "lookup", "look up", "browse"]):
        needs_tools.append("web.search")
    if any(k in lower for k in ["run code", "calculate", "python script", "execute"]):
        needs_tools.append("sandbox.exec")

    # Immediate hard check: if it's code/dev, force domain to "dev"
    if is_dev_request(prompt):
        return {
            "domain": "dev",
            "complexity": "high" if len(prompt) > 80 else "low",
            "needs_tools": ["sandbox.exec"] if ("run" in lower or "execute" in lower) else [],
            "sensitivity": "normal",
            "confidence": 0.99
        }

    # If Gemini key is available, call structured classifier
    if gemini_api_key and gemini_api_key != "your_gemini_api_key_here":
        url = f"https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key={gemini_api_key}"
        payload = {
            "contents": [{"parts": [{"text": f"Request: {prompt}"}]}],
            "systemInstruction": {"parts": [{"text": CLASSIFIER_PROMPT}]},
            "generationConfig": {"temperature": 0.1, "responseMimeType": "application/json"}
        }
        try:
            req = urllib.request.Request(url, data=json.dumps(payload).encode("utf-8"), headers={"Content-Type": "application/json"})
            with urllib.request.urlopen(req, timeout=8) as resp:
                data = json.loads(resp.read().decode("utf-8"))
                text = data["candidates"][0]["content"]["parts"][0]["text"].strip()
                clean = re.sub(r"^```json\s*", "", text)
                clean = re.sub(r"```$", "", clean).strip()
                verdict = json.loads(clean)

                if is_dev_request(prompt):
                    verdict["domain"] = "dev"

                if needs_tools:
                    verdict["needs_tools"] = list(set(verdict.get("needs_tools", []) + needs_tools))
                return verdict
        except Exception as e:
            print(f"[Jev Router Classifier Warning] {e}")

    # Fallback heuristic
    domain = "chat"
    complexity = "low"
    if needs_tools and any(t.startswith("gmail") or t.startswith("calendar") for t in needs_tools):
        domain = "ops"
    elif any(k in lower for k in ["search", "compare", "research", "analyze"]):
        domain = "research"
        complexity = "high"
    elif any(k in lower for k in ["write", "essay", "blog", "summary", "poem", "story", "draft"]):
        domain = "writing"
        complexity = "high" if len(prompt) > 60 else "low"

    return {
        "domain": domain,
        "complexity": complexity,
        "needs_tools": needs_tools,
        "sensitivity": "normal",
        "confidence": 0.95
    }

def resolve_model(verdict: Dict[str, Any], override: Optional[str] = None) -> Tuple[str, str]:
    """Step 3: Look up routing table."""
    if override:
        return override, "manual_override"

    domain = verdict.get("domain", "chat")
    complexity = verdict.get("complexity", "low")

    role_alias = ROUTING_TABLE.get(domain, {}).get(complexity, "orchestrator")
    model_id = MODEL_ROSTER.get(role_alias, "gpt-4o-mini")
    return model_id, role_alias
