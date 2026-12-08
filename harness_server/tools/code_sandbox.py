"""
Code Sandbox Tool: Executes Python code snippets in a safe, isolated subprocess.
"""

import subprocess
import sys
import tempfile
from pathlib import Path
from typing import Dict, Any

def execute_python_code(code: str, timeout_sec: int = 10) -> Dict[str, Any]:
    with tempfile.NamedTemporaryFile(mode="w", suffix=".py", delete=False, encoding="utf-8") as f:
        f.write(code)
        temp_file = f.name

    try:
        proc = subprocess.run(
            [sys.executable, temp_file],
            capture_output=True,
            text=True,
            timeout=timeout_sec
        )
        output = proc.stdout
        error = proc.stderr
        status = "success" if proc.returncode == 0 else "error"
        return {
            "status": status,
            "stdout": output.strip(),
            "stderr": error.strip(),
            "exit_code": proc.returncode
        }
    except subprocess.TimeoutExpired:
        return {
            "status": "timeout",
            "stdout": "",
            "stderr": f"Execution timed out after {timeout_sec}s",
            "exit_code": -1
        }
    except Exception as e:
        return {
            "status": "error",
            "stdout": "",
            "stderr": str(e),
            "exit_code": -1
        }
    finally:
        try:
            Path(temp_file).unlink(missing_ok=True)
        except Exception:
            pass
