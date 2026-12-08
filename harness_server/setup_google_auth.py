"""
One-click Google OAuth setup for Gmail & Calendar
Connects your Google Account using kperson.json so Jev can send real emails and create real calendar events.
"""

import json
import os
import sys
import urllib.parse
import urllib.request
import webbrowser
from http.server import HTTPServer, BaseHTTPRequestHandler
from pathlib import Path
import socket

ROOT_DIR = Path(r"C:\Users\LENOVO\Desktop\dmmos R_V")
CREDENTIALS_PATH = ROOT_DIR / "kperson.json"
TOKEN_PATHS = [
    Path(__file__).parent / "google_token.json",
    ROOT_DIR / "google_token.json"
]

SCOPES = [
    "https://www.googleapis.com/auth/gmail.send",
    "https://www.googleapis.com/auth/gmail.compose",
    "https://www.googleapis.com/auth/gmail.modify",
    "https://www.googleapis.com/auth/calendar",
    "https://www.googleapis.com/auth/calendar.events"
]

class CallbackHandler(BaseHTTPRequestHandler):
    def do_GET(self):
        query = urllib.parse.urlparse(self.path).query
        params = urllib.parse.parse_qs(query)
        if "code" in params:
            self.server.auth_code = params["code"][0]
            self.send_response(200)
            self.send_header("Content-Type", "text/html")
            self.end_headers()
            html = """
            <!DOCTYPE html>
            <html>
            <head><title>Jev Connected</title></head>
            <body style='font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; text-align: center; padding: 60px; background: #0D1117; color: #E6EDF3;'>
                <div style='background: #161B22; border: 1px solid #30363D; border-radius: 16px; padding: 40px; max-width: 500px; margin: 0 auto; box-shadow: 0 8px 24px rgba(0,0,0,0.5);'>
                    <div style='font-size: 56px; margin-bottom: 16px;'>✅</div>
                    <h1 style='color: #2EA043; margin-bottom: 8px;'>Google Account Connected!</h1>
                    <p style='color: #8B949E; font-size: 16px; line-height: 1.5;'>Jev Agent can now send real emails from your Gmail and add events to your Google Calendar.</p>
                    <p style='color: #58A6FF; margin-top: 24px; font-weight: 500;'>You can safely close this browser window and return to your app.</p>
                </div>
            </body>
            </html>
            """
            self.wfile.write(html.encode("utf-8"))
        else:
            self.send_response(400)
            self.end_headers()
            self.wfile.write(b"Failed to receive authorization code.")

    def log_message(self, format, *args):
        pass

def run_oauth_flow():
    if not CREDENTIALS_PATH.exists():
        print(f"[!] kperson.json not found at {CREDENTIALS_PATH}")
        return

    with open(CREDENTIALS_PATH, "r", encoding="utf-8") as f:
        data = json.load(f)
        installed = data.get("installed") or data.get("web") or {}
        client_id = installed.get("client_id")
        client_secret = installed.get("client_secret")

    if not client_id or not client_secret:
        print("[!] Invalid kperson.json: missing client_id or client_secret")
        return

    port = 8088
    # For Google OAuth desktop client, redirect_uri can be http://localhost:{port} or http://127.0.0.1:{port}
    redirect_uri = f"http://localhost:{port}"
    scope_str = " ".join(SCOPES)

    auth_url = (
        f"https://accounts.google.com/o/oauth2/auth?"
        f"client_id={urllib.parse.quote(client_id)}&"
        f"redirect_uri={urllib.parse.quote(redirect_uri)}&"
        f"response_type=code&"
        f"scope={urllib.parse.quote(scope_str)}&"
        f"access_type=offline&"
        f"prompt=consent"
    )

    print("\n" + "=" * 65)
    print("      GOOGLE WORKSPACE AUTHENTICATION FOR JEV AGENT")
    print("=" * 65)
    print("\n[1] Opening your browser to Google OAuth login...")
    print(f"\nIf browser does not open automatically, copy-paste this URL into your browser:\n\n{auth_url}\n")

    try:
        webbrowser.open(auth_url)
    except Exception:
        pass

    try:
        server = HTTPServer(("localhost", port), CallbackHandler)
    except OSError:
        server = HTTPServer(("127.0.0.1", port), CallbackHandler)
        
    server.auth_code = None

    print("[*] Waiting for your authorization in the browser (timeout: 180s)...")
    server.timeout = 180
    while not server.auth_code:
        server.handle_request()

    code = server.auth_code
    if not code:
        print("[-] Timed out waiting for authorization code.")
        return

    print("\n[+] Authorization code received! Exchanging for permanent tokens...")

    token_url = "https://oauth2.googleapis.com/token"
    token_payload = urllib.parse.urlencode({
        "code": code,
        "client_id": client_id,
        "client_secret": client_secret,
        "redirect_uri": redirect_uri,
        "grant_type": "authorization_code"
    }).encode("utf-8")

    req = urllib.request.Request(token_url, data=token_payload, method="POST")
    try:
        with urllib.request.urlopen(req) as resp:
            tokens = json.loads(resp.read().decode("utf-8"))
            for p in TOKEN_PATHS:
                p.parent.mkdir(parents=True, exist_ok=True)
                with open(p, "w", encoding="utf-8") as f:
                    json.dump(tokens, f, indent=2)

            print(f"\n" + "=" * 65)
            print(f"  SUCCESS! Google Workspace is fully authorized!")
            print(f"  Token saved to: {TOKEN_PATHS[0]}")
            print(f"  Jev can now send real emails from Gmail and add events to Calendar!")
            print(f"=" * 65 + "\n")
    except Exception as e:
        print(f"[-] Token exchange error: {e}")

if __name__ == "__main__":
    run_oauth_flow()
