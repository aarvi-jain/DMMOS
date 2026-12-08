"""
Web Search & Fetch Tool: Provides live web search and content retrieval.
"""

import json
import urllib.parse
import urllib.request
from typing import Dict, Any, List

def search_web(query: str, max_results: int = 5) -> List[Dict[str, str]]:
    """Performs web search using DuckDuckGo Instant Answer API."""
    url = f"https://api.duckduckgo.com/?q={urllib.parse.quote(query)}&format=json&no_html=1&skip_disambig=1"
    try:
        req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"})
        with urllib.request.urlopen(req, timeout=10) as resp:
            data = json.loads(resp.read().decode("utf-8"))
            results = []
            if data.get("Abstract"):
                results.append({"title": data.get("Heading", "Summary"), "snippet": data.get("Abstract"), "url": data.get("AbstractURL")})
            for topic in data.get("RelatedTopics", [])[:max_results]:
                if isinstance(topic, dict) and "Text" in topic:
                    results.append({"title": topic.get("FirstURL", "").split("/")[-1].replace("_", " "), "snippet": topic.get("Text"), "url": topic.get("FirstURL")})
            return results
    except Exception as e:
        print(f"[Web Search Error] {e}")
        return []

def fetch_url(url: str, max_chars: int = 2000) -> str:
    """Fetches textual content from a webpage."""
    try:
        req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"})
        with urllib.request.urlopen(req, timeout=10) as resp:
            raw = resp.read().decode("utf-8", errors="ignore")
            # Strip tags simply
            import re
            clean = re.sub(r"<[^>]+>", " ", raw)
            clean = re.sub(r"\s+", " ", clean).strip()
            return clean[:max_chars]
    except Exception as e:
        return f"Error fetching {url}: {e}"
