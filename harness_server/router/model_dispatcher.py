"""
Multi-Model Dispatcher
Dispatches prompts to Anthropic Claude (Coding), OpenAI GPT (General Chat & Ops), and Google Gemini (Writing & Creative).
Includes automatic fallback chains.
"""

import json
import os
import urllib.request
from pathlib import Path
from typing import Optional, Dict, Any, List, Tuple

BASE_DIR = Path(__file__).parent.parent
for env_file in [BASE_DIR / ".env", BASE_DIR / ".env.txt"]:
    if env_file.exists():
        with open(env_file, "r", encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if line and not line.startswith("#") and "=" in line:
                    k, v = line.split("=", 1)
                    if k.strip() not in os.environ:
                        os.environ[k.strip()] = v.strip()


def call_claude(prompt: str, model: str = "claude-sonnet-5-5", system_prompt: Optional[str] = None) -> Optional[str]:
    key = os.getenv("ANTHROPIC_API_KEY", "").strip()
    if not key or key == "your_anthropic_api_key_here":
        return None

    target_model = model if model.startswith("claude-") else "claude-sonnet-5-5"
    payload = {
        "model": target_model,
        "max_tokens": 4096,
        "messages": [{"role": "user", "content": prompt}]
    }
    if system_prompt:
        payload["system"] = system_prompt

    try:
        req = urllib.request.Request(
            "https://api.anthropic.com/v1/messages",
            data=json.dumps(payload).encode("utf-8"),
            headers={
                "x-api-key": key,
                "anthropic-version": "2023-06-01",
                "Content-Type": "application/json"
            }
        )
        with urllib.request.urlopen(req, timeout=35) as resp:
            data = json.loads(resp.read().decode("utf-8"))
            texts = [c.get("text", "") for c in data.get("content", []) if c.get("type") == "text"]
            if texts:
                return "\n".join(texts).strip()
            # Fallback if first block directly has text
            first = data.get("content", [{}])[0]
            return first.get("text") or first.get("thinking")
    except Exception as e:
        print(f"[Claude Dispatch Error] {e}")
        return None


def call_openai(prompt: str, model: str = "gpt-4o-mini", system_prompt: Optional[str] = None) -> Optional[str]:
    key = os.getenv("OPENAI_API_KEY", "").strip()
    if not key or key == "your_openai_api_key_here":
        return None

    target_model = model if model.startswith("gpt-") else "gpt-4o-mini"
    messages = []
    if system_prompt:
        messages.append({"role": "system", "content": system_prompt})
    messages.append({"role": "user", "content": prompt})

    payload = {
        "model": target_model,
        "messages": messages,
        "temperature": 0.7
    }

    try:
        req = urllib.request.Request(
            "https://api.openai.com/v1/chat/completions",
            data=json.dumps(payload).encode("utf-8"),
            headers={
                "Authorization": f"Bearer {key}",
                "Content-Type": "application/json"
            }
        )
        with urllib.request.urlopen(req, timeout=30) as resp:
            data = json.loads(resp.read().decode("utf-8"))
            return data["choices"][0]["message"]["content"]
    except Exception as e:
        print(f"[OpenAI Dispatch Error] {e}")
        return None


def call_gemini(prompt: str, model: str = "gemini-2.5-flash", system_prompt: Optional[str] = None) -> Optional[str]:
    key = os.getenv("GEMINI_API_KEY", "").strip()
    if not key or key == "your_gemini_api_key_here":
        return None

    target_model = model if model.startswith("gemini-") else "gemini-2.5-flash"
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{target_model}:generateContent?key={key}"

    payload = {
        "contents": [{"parts": [{"text": prompt}]}]
    }
    if system_prompt:
        payload["systemInstruction"] = {"parts": [{"text": system_prompt}]}

    try:
        req = urllib.request.Request(
            url,
            data=json.dumps(payload).encode("utf-8"),
            headers={"Content-Type": "application/json"}
        )
        with urllib.request.urlopen(req, timeout=30) as resp:
            data = json.loads(resp.read().decode("utf-8"))
            candidates = data.get("candidates", [])
            if candidates:
                return candidates[0]["content"]["parts"][0]["text"]
    except Exception as e:
        print(f"[Gemini Dispatch Error] {e}")
        return None


def dispatch_to_model(model_name: str, prompt: str, system_prompt: Optional[str] = None) -> Tuple[str, str]:
    """Dispatches to the model best suited for the task:
    - Coding/Dev: Claude (claude-sonnet-5-5)
    - Writing/Creative: Gemini (gemini-2.5-pro / flash)
    - General/Chat/Ops: OpenAI GPT (gpt-4o / mini)
    """
    name_lower = model_name.lower()
    print(f"[*] Dispatching to model: {model_name}")

    # 1. Claude Route (Dev / Code)
    if "claude" in name_lower or "coder" in name_lower:
        res = call_claude(prompt, model=model_name, system_prompt=system_prompt)
        if res:
            return res, "Claude Sonnet 5.5 (Anthropic)"
        print("[Dispatcher] Claude failed, falling back to GPT-4o")
        res = call_openai(prompt, model="gpt-4o", system_prompt=system_prompt)
        if res:
            return res, "GPT-4o (Fallback from Claude)"

    # 2. OpenAI GPT Route (General / Chat / Ops)
    if name_lower.startswith("gpt-") or "chat" in name_lower or "orchestrator" in name_lower or "ops" in name_lower:
        res = call_openai(prompt, model=model_name, system_prompt=system_prompt)
        if res:
            label = "GPT-4o (OpenAI)" if "4o" in name_lower and "mini" not in name_lower else "GPT-4o Mini (OpenAI)"
            return res, label
        print("[Dispatcher] OpenAI failed, falling back to Gemini")
        res = call_gemini(prompt, model="gemini-2.5-flash", system_prompt=system_prompt)
        if res:
            return res, "Gemini 2.5 Flash (Fallback)"

    # 3. Gemini Route (Writing / Creative / Research)
    if name_lower.startswith("gemini-") or "writer" in name_lower or "research" in name_lower or "tutor" in name_lower:
        res = call_gemini(prompt, model=model_name, system_prompt=system_prompt)
        if res:
            label = "Gemini 2.5 Pro (Google)" if "pro" in name_lower else "Gemini 2.5 Flash (Google)"
            return res, label
        print("[Dispatcher] Gemini failed, falling back to GPT-4o")
        res = call_openai(prompt, model="gpt-4o-mini", system_prompt=system_prompt)
        if res:
            return res, "GPT-4o Mini (Fallback)"

    # Catch-all
    res = call_openai(prompt, model="gpt-4o-mini", system_prompt=system_prompt)
    if res:
        return res, "GPT-4o Mini"
    res = call_gemini(prompt, model="gemini-2.5-flash", system_prompt=system_prompt)
    if res:
        return res, "Gemini 2.5 Flash"

    return "No model provider responded.", "None"
