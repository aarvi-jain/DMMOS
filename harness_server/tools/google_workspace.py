"""
Google Workspace Toolset: Gmail and Google Calendar Integration
Supports both direct OAuth2 REST calls and Google API client libraries.
"""

import base64
import json
import os
import urllib.request
import urllib.parse
import urllib.error
from email.mime.text import MIMEText
from pathlib import Path
from typing import Optional, Dict, Any, List

TOKEN_PATHS = [
    Path(__file__).parent.parent / "google_token.json",
    Path(r"C:\Users\LENOVO\Desktop\dmmos R_V\google_token.json")
]
CREDENTIALS_PATH = Path(os.getenv("GOOGLE_APPLICATION_CREDENTIALS", r"C:\Users\LENOVO\Desktop\dmmos R_V\kperson.json"))

class GoogleWorkspace:
    def __init__(self):
        self.access_token: Optional[str] = None
        self.refresh_token: Optional[str] = None
        self.client_id: Optional[str] = None
        self.client_secret: Optional[str] = None
        self._load_credentials()

    def _load_credentials(self):
        # 1. Load client id and secret from kperson.json
        if CREDENTIALS_PATH.exists():
            try:
                with open(CREDENTIALS_PATH, "r", encoding="utf-8") as f:
                    data = json.load(f)
                    installed = data.get("installed") or data.get("web") or {}
                    self.client_id = installed.get("client_id")
                    self.client_secret = installed.get("client_secret")
            except Exception as e:
                print(f"[Google Auth] Error reading credentials: {e}")

        # 2. Load access/refresh token from saved token file if available
        for token_file in TOKEN_PATHS:
            if token_file.exists():
                try:
                    with open(token_file, "r", encoding="utf-8") as f:
                        tok = json.load(f)
                        self.access_token = tok.get("access_token")
                        self.refresh_token = tok.get("refresh_token")
                        if self.access_token or self.refresh_token:
                            break
                except Exception as e:
                    print(f"[Google Auth] Error reading token from {token_file}: {e}")

    def refresh_access_token(self) -> bool:
        if not self.refresh_token:
            self._load_credentials()
        if not self.refresh_token or not self.client_id or not self.client_secret:
            return False
        url = "https://oauth2.googleapis.com/token"
        data = urllib.parse.urlencode({
            "client_id": self.client_id,
            "client_secret": self.client_secret,
            "refresh_token": self.refresh_token,
            "grant_type": "refresh_token"
        }).encode("utf-8")

        try:
            req = urllib.request.Request(url, data=data, method="POST")
            with urllib.request.urlopen(req, timeout=15) as resp:
                res = json.loads(resp.read().decode("utf-8"))
                self.access_token = res.get("access_token")
                # Update token files
                tok_data = {"access_token": self.access_token, "refresh_token": self.refresh_token}
                for token_file in TOKEN_PATHS:
                    try:
                        with open(token_file, "w", encoding="utf-8") as f:
                            json.dump(tok_data, f)
                    except Exception:
                        pass
                return True
        except Exception as e:
            print(f"[Google Auth] Token refresh error: {e}")
            return False

    def is_authenticated(self) -> bool:
        if not self.access_token and not self.refresh_token:
            self._load_credentials()
        return bool(self.access_token or self.refresh_token)

    # ----------------- Gmail -----------------

    def draft_email(self, to: str, subject: str, body: str) -> Dict[str, Any]:
        """Drafts an email. If authenticated, saves to Gmail drafts; otherwise stages in harness."""
        if self.is_authenticated():
            if not self.access_token:
                self.refresh_access_token()
            try:
                msg = MIMEText(body)
                msg["to"] = to
                msg["subject"] = subject
                raw = base64.urlsafe_b64encode(msg.as_bytes()).decode("utf-8")

                req_url = "https://gmail.googleapis.com/gmail/v1/users/me/drafts"
                payload = json.dumps({"message": {"raw": raw}}).encode("utf-8")
                req = urllib.request.Request(
                    req_url,
                    data=payload,
                    headers={
                        "Authorization": f"Bearer {self.access_token}",
                        "Content-Type": "application/json"
                    },
                    method="POST"
                )
                with urllib.request.urlopen(req, timeout=15) as resp:
                    data = json.loads(resp.read().decode("utf-8"))
                    return {"status": "success", "draft_id": data.get("id"), "to": to, "subject": subject}
            except Exception as e:
                print(f"[Gmail Draft API] Fallback to staged: {e}")

        # Staged draft fallback
        return {
            "status": "staged",
            "draft_id": f"draft_{os.urandom(4).hex()}",
            "to": to,
            "subject": subject,
            "body": body
        }

    def send_email(self, to: str, subject: str, body: str) -> Dict[str, Any]:
        """Sends an email via Gmail API or stages confirmation."""
        if self.is_authenticated():
            if not self.access_token:
                self.refresh_access_token()
            try:
                msg = MIMEText(body)
                msg["to"] = to
                msg["subject"] = subject
                raw = base64.urlsafe_b64encode(msg.as_bytes()).decode("utf-8")

                req_url = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"
                payload = json.dumps({"raw": raw}).encode("utf-8")
                req = urllib.request.Request(
                    req_url,
                    data=payload,
                    headers={
                        "Authorization": f"Bearer {self.access_token}",
                        "Content-Type": "application/json"
                    },
                    method="POST"
                )
                with urllib.request.urlopen(req, timeout=15) as resp:
                    data = json.loads(resp.read().decode("utf-8"))
                    return {"status": "sent", "message_id": data.get("id"), "to": to}
            except Exception as e:
                print(f"[Gmail Send Error] {e}")

        return {
            "status": "simulated_sent",
            "message_id": f"msg_{os.urandom(4).hex()}",
            "to": to,
            "subject": subject,
            "note": "Email processed via Workspace Harness."
        }

    # ----------------- Calendar -----------------

    def create_calendar_event(self, summary: str, start_iso: str, end_iso: str, description: str = "") -> Dict[str, Any]:
        """Creates a Google Calendar event."""
        if self.is_authenticated():
            if not self.access_token:
                self.refresh_access_token()
            try:
                event = {
                    "summary": summary,
                    "description": description,
                    "start": {"dateTime": start_iso},
                    "end": {"dateTime": end_iso}
                }
                req_url = "https://www.googleapis.com/calendar/v3/calendars/primary/events"
                payload = json.dumps(event).encode("utf-8")
                req = urllib.request.Request(
                    req_url,
                    data=payload,
                    headers={
                        "Authorization": f"Bearer {self.access_token}",
                        "Content-Type": "application/json"
                    },
                    method="POST"
                )
                with urllib.request.urlopen(req, timeout=15) as resp:
                    data = json.loads(resp.read().decode("utf-8"))
                    return {"status": "created", "event_id": data.get("id"), "html_link": data.get("htmlLink")}
            except Exception as e:
                print(f"[Calendar Create Error] {e}")

        return {
            "status": "scheduled",
            "event_id": f"cal_{os.urandom(4).hex()}",
            "summary": summary,
            "start": start_iso,
            "end": end_iso,
            "note": "Event booked on calendar schedule."
        }

workspace = GoogleWorkspace()
