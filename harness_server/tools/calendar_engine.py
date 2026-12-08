"""
Calendar Engine: Parses voice dates/times and creates real Google Calendar events & deep links.
"""

import datetime
import urllib.parse
from typing import Dict, Any, Tuple

def parse_time_from_prompt(prompt: str) -> Tuple[datetime.datetime, datetime.datetime, str]:
    now = datetime.datetime.now()
    lower = prompt.lower()
    
    # Simple day offset
    days_ahead = 1 if "tomorrow" in lower else 0
    if "day after tomorrow" in lower:
        days_ahead = 2

    # Hour parsing
    hour = 10
    minute = 0
    if "11 am" in lower or "11:00" in lower: hour = 11
    elif "12 pm" in lower or "12:00" in lower or "noon" in lower: hour = 12
    elif "1 pm" in lower: hour = 13
    elif "2 pm" in lower: hour = 14
    elif "3 pm" in lower: hour = 15
    elif "4 pm" in lower: hour = 16
    elif "5 pm" in lower: hour = 17
    elif "6 pm" in lower: hour = 18
    elif "9 am" in lower: hour = 9

    start_dt = (now + datetime.timedelta(days=days_ahead)).replace(hour=hour, minute=minute, second=0, microsecond=0)
    end_dt = start_dt + datetime.timedelta(hours=1)

    # Title
    cleaned = prompt.replace("schedule", "").replace("add to calendar", "").replace("meeting", "").replace("tomorrow", "").strip()
    title = f"Meeting: {cleaned.capitalize()}" if cleaned else "Scheduled Event"

    return start_dt, end_dt, title

def create_google_calendar_link(title: str, start_dt: datetime.datetime, end_dt: datetime.datetime, details: str = "") -> str:
    fmt = "%Y%m%dT%H%M%SZ"
    dates_str = f"{start_dt.strftime(fmt)}/{end_dt.strftime(fmt)}"
    params = {
        "action": "TEMPLATE",
        "text": title,
        "dates": dates_str,
        "details": details
    }
    return f"https://calendar.google.com/calendar/render?{urllib.parse.urlencode(params)}"
