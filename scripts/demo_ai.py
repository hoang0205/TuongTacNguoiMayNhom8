"""Start an isolated, temporary Mây Học AI demo with four simulated observations."""
import base64
import datetime
import json
import socket
import subprocess
import sys
import time
from pathlib import Path
from urllib.request import Request, build_opener, HTTPRedirectHandler
from urllib.error import URLError

PORT = 18081
ROOT = f"http://127.0.0.1:{PORT}/api"
HERE = Path(__file__).resolve().parent


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def api(route, payload=None):
    headers = {"Authorization": "Basic " + base64.b64encode(b"parent:demo12345").decode(),
               "Content-Type": "application/json"}
    data = None if payload is None else json.dumps(payload).encode()
    with build_opener(NoRedirect).open(Request(ROOT + route, data, headers), timeout=5) as response:
        return json.load(response)


def main():
    jar = HERE / "may-hoc.jar"
    if not jar.is_file():
        jar = next((HERE.parent / "backend/target").glob("learning-analytics-*.jar"), None)
    if not jar:
        sys.exit("Cần đóng gói máy chủ trước bằng ./mvnw package trong thư mục backend.")
    with socket.socket() as check:
        check.bind(("127.0.0.1", PORT))
    process = subprocess.Popen(["java", "-Xmx320m", "-jar", str(jar),
        "--server.address=127.0.0.1", f"--server.port={PORT}", "--app.discovery.enabled=false",
        "--spring.datasource.url=jdbc:h2:mem:maydemo;DB_CLOSE_DELAY=-1",
        "--spring.datasource.username=sa", "--spring.datasource.password=", "--spring.profiles.active=default",
        "--app.seed-demo=true", "--app.demo-password=demo12345"])
    try:
        for _ in range(90):
            if process.poll() is not None:
                sys.exit("Máy chủ không khởi động được.")
            try:
                if api("/health").get("status") == "UP":
                    break
            except URLError:
                time.sleep(1)
        else:
            sys.exit("Quá thời gian chờ máy chủ.")
        zone = datetime.timezone(datetime.timedelta(hours=7))
        day = (datetime.datetime.now(zone).date() - datetime.date(1970, 1, 1)).days
        observations = [("YES", None), ("HELP", "khăn len"), ("NO", "đan"), ("HELP", "len")]
        api("/profiles/new/path-results", [
            dict(clientId=f"demoAI{i}", itemId=f"demo{i}", sessionIndex=0, step="FOCUS",
                 strand="M1", observation=label, transfer=False, errorType="RHYME" if example else None,
                 example=example, day=day) for i, (label, example) in enumerate(observations)])
        advice = api("/profiles/new/ai/advice")
        if (advice["topic"], advice["yes"], advice["help"], advice["no"]) != ("RHYME", 1, 2, 1):
            sys.exit("Dữ liệu thử chưa khớp.")
        print("Đã sẵn sàng. Máy ảo dùng http://10.0.2.2:18081/api/ — parent / demo12345 — Bạn Mây.",
              advice["reason"], "Nhấn Ctrl+C để đóng và xóa dữ liệu trong bộ nhớ.", sep="\n", flush=True)
        process.wait()
    except KeyboardInterrupt:
        pass
    finally:
        if process.poll() is None:
            process.terminate()
            process.wait(timeout=20)


if __name__ == "__main__":
    main()
