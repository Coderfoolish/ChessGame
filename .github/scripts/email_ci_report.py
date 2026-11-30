"""Email the last day's Android CI/CD failures using Gmail SMTP."""

import json
import os
import smtplib
import ssl
import subprocess
from datetime import datetime, timedelta, timezone
from email.message import EmailMessage
from zoneinfo import ZoneInfo

FAILURES = {"failure", "timed_out", "startup_failure", "action_required"}
MAX_LOG_RUNS = 10
MAX_LOG_CHARS = 4_000


def failed_runs(repository, start, end):
    lookback = start - timedelta(days=1)
    pages = subprocess.check_output(
        [
            "gh", "api", "--method", "GET", "--paginate", "--slurp",
            f"repos/{repository}/actions/workflows/android.yml/runs",
            "-f", "status=completed",
            "-f", f"created=>={lookback.isoformat(timespec='seconds')}",
            "-F", "per_page=100",
        ],
        text=True,
        timeout=60,
    )
    return [
        run
        for page in json.loads(pages)
        for run in page["workflow_runs"]
        if run["conclusion"] in FAILURES
        and start <= datetime.fromisoformat(run["updated_at"]) <= end
    ]


def failure_log(run_id):
    try:
        result = subprocess.run(
            ["gh", "run", "view", str(run_id), "--log-failed"],
            capture_output=True,
            text=True,
            errors="replace",
            timeout=20,
            check=True,
        )
    except (subprocess.TimeoutExpired, subprocess.CalledProcessError):
        return "Chưa tải được log. Xem liên kết lần chạy."
    log = result.stdout.strip()
    if len(log) > MAX_LOG_CHARS:
        return "[Chỉ trích phần cuối của log]\n" + log[-MAX_LOG_CHARS:]
    return log or "GitHub chưa trả về log lỗi cho lần chạy này."


def make_report(runs, start, now):
    local_zone = ZoneInfo("Asia/Bangkok")
    local_start = start.astimezone(local_zone)
    local_now = now.astimezone(local_zone)
    lines = [
        f"Khoảng thời gian (UTC+7) {local_start:%Y-%m-%d %H:%M} đến {local_now:%Y-%m-%d %H:%M}.",
        f"Số lần chạy Android CI/CD kết thúc với lỗi: {len(runs)}.",
    ]
    for index, run in enumerate(runs):
        lines.extend([
            "",
            f"#{run['run_number']} · {run['head_branch']} · "
            f"{run['head_sha'][:7]} · {run['conclusion']}",
            run["html_url"],
        ])
        if index < MAX_LOG_RUNS:
            lines.append(failure_log(run["id"]))
    if len(runs) > MAX_LOG_RUNS:
        lines.extend(["", f"Email kèm log của {MAX_LOG_RUNS} lượt đầu. Xem các liên kết để đọc log còn lại."])
    return "\n".join(lines)


def main():
    required = ("GH_REPO", "REPORT_TO", "SMTP_USERNAME", "SMTP_APP_PASSWORD")
    missing = [key for key in required if not os.environ.get(key)]
    if missing:
        raise SystemExit("Thiếu cấu hình báo cáo: " + ", ".join(missing))

    repository = os.environ["GH_REPO"]
    sender = os.environ["SMTP_USERNAME"]
    now = datetime.now(timezone.utc)
    start = now - timedelta(days=1)
    runs = failed_runs(repository, start, now)

    message = EmailMessage()
    message["Subject"] = f"[ChessGame] CI/CD - {len(runs)} lần chạy lỗi"
    message["From"] = sender
    message["To"] = os.environ["REPORT_TO"]
    message.set_content(make_report(runs, start, now))

    with smtplib.SMTP_SSL("smtp.gmail.com", 465, timeout=30, context=ssl.create_default_context()) as smtp:
        smtp.login(sender, os.environ["SMTP_APP_PASSWORD"])
        smtp.send_message(message)


if __name__ == "__main__":
    main()
