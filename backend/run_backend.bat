@echo off
REM Starts the Vyapaar AI backend on all interfaces, port 8000.
REM Emulator uses http://10.0.2.2:8000/ ; a real phone on the same Wi-Fi uses http://<PC-IP>:8000/
cd /d %~dp0
python -m pip install -q -r requirements.txt
python -m uvicorn app.main:app --host 0.0.0.0 --port 8000
