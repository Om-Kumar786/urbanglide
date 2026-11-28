#!/usr/bin/env python3
"""
UrbanGlide Penalty & Reward Calculation Sidecar
Runs alongside ride-service on 127.0.0.1:8093 to evaluate driver/customer faults,
enforce anti-collusion pair caps, and compute next-ride discounts or driver bonuses.
"""

from collections import defaultdict
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import os

HOST = os.environ.get("SIDECAR_HOST", "127.0.0.1")
PORT = int(os.environ.get("SIDECAR_PORT", "8093"))

DRIVER_FAULTS = {
    "DRIVER_CANCELLED": 50.0,
    "DRIVER_LATE": 35.0,
    "ROUTE_DEVIATION": 75.0,
}

CUSTOMER_FAULTS = {
    "CUSTOMER_NO_SHOW": 50.0,
    "CUSTOMER_LATE_CANCEL": 40.0,
}

MAX_NEXT_RIDE_DISCOUNT = 50.0
MAX_DRIVER_BONUS = 50.0
MAX_REWARDS_PER_PAIR_24H = 2

# In-memory anti-collusion tracker: (passengerUsername, driverId) -> list[datetime]
pair_reward_history = defaultdict(list)


def evaluate_penalty(payload: dict) -> tuple[int, dict]:
    fault_by = str(payload.get("faultBy", "")).strip().upper()
    reason = str(payload.get("reason", "")).strip().upper()
    passenger = str(payload.get("passengerUsername", "passenger")).strip()
    driver_id = payload.get("driverId")
    try:
        fare = float(payload.get("fare", 150.0))
    except (TypeError, ValueError):
        return 400, {"error": "Invalid fare value"}

    if fault_by not in ("DRIVER", "CUSTOMER"):
        return 400, {"error": "faultBy must be DRIVER or CUSTOMER"}

    now = datetime.now(timezone.utc)
    cutoff = now - timedelta(hours=24)
    pair_key = (passenger, str(driver_id))
    pair_reward_history[pair_key] = [ts for ts in pair_reward_history[pair_key] if ts > cutoff]
    collusion_blocked = len(pair_reward_history[pair_key]) >= MAX_REWARDS_PER_PAIR_24H

    driver_penalty = 0.0
    customer_penalty = 0.0
    customer_discount = 0.0
    driver_bonus = 0.0
    note = "Evaluated by Penalty Sidecar"

    if fault_by == "DRIVER":
        if reason not in DRIVER_FAULTS:
            return 400, {
                "error": f"Invalid driver fault reason. Allowed: {sorted(DRIVER_FAULTS.keys())}"
            }
        driver_penalty = DRIVER_FAULTS[reason]
        if collusion_blocked:
            note = "Anti-collusion limit reached for this passenger-driver pair; discount withheld"
        else:
            customer_discount = round(min(max(fare, 0.0) * 0.20, MAX_NEXT_RIDE_DISCOUNT), 2)
            pair_reward_history[pair_key].append(now)
            note = f"Customer awarded {customer_discount} discount on next ride"
    else:
        if reason not in CUSTOMER_FAULTS:
            return 400, {
                "error": f"Invalid customer fault reason. Allowed: {sorted(CUSTOMER_FAULTS.keys())}"
            }
        customer_penalty = CUSTOMER_FAULTS[reason]
        if collusion_blocked:
            note = "Anti-collusion limit reached for this passenger-driver pair; driver bonus withheld"
        else:
            driver_bonus = round(min(customer_penalty * 0.75, MAX_DRIVER_BONUS), 2)
            pair_reward_history[pair_key].append(now)
            note = f"Driver awarded {driver_bonus} compensation benefit"

    return 200, {
        "faultBy": fault_by,
        "reason": reason,
        "driverPenalty": driver_penalty,
        "customerPenalty": customer_penalty,
        "customerDiscount": customer_discount,
        "driverBonus": driver_bonus,
        "collusionBlocked": collusion_blocked,
        "evaluatedBy": "PENALTY-SIDECAR-PYTHON",
        "note": note,
    }


class SidecarHandler(BaseHTTPRequestHandler):
    def _send_json(self, status_code: int, body: dict):
        encoded = json.dumps(body).encode("utf-8")
        self.send_response(status_code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(encoded)))
        self.end_headers()
        self.wfile.write(encoded)

    def do_GET(self):
        if self.path == "/health":
            self._send_json(200, {
                "status": "UP",
                "sidecar": "penalty-calculator",
                "port": PORT,
            })
            return
        self._send_json(404, {"error": "Not found"})

    def _read_request_body(self) -> bytes:
        transfer_encoding = self.headers.get("Transfer-Encoding", "").lower()
        if "chunked" in transfer_encoding:
            chunks = []
            while True:
                size_line = self.rfile.readline().strip()
                if not size_line:
                    break
                chunk_size = int(size_line.split(b";")[0], 16)
                if chunk_size == 0:
                    while True:
                        trailer = self.rfile.readline()
                        if trailer in (b"\r\n", b"\n", b""):
                            break
                    break
                chunks.append(self.rfile.read(chunk_size))
                self.rfile.readline()
            return b"".join(chunks)

        length = int(self.headers.get("Content-Length", "0"))
        return self.rfile.read(length) if length > 0 else b"{}"

    def do_POST(self):
        if self.path != "/evaluate":
            self._send_json(404, {"error": "Not found"})
            return
        raw = self._read_request_body()
        try:
            payload = json.loads((raw or b"{}").decode("utf-8"))
        except json.JSONDecodeError:
            self._send_json(400, {"error": "Invalid JSON body"})
            return

        status_code, result = evaluate_penalty(payload)
        self._send_json(status_code, result)

    def log_message(self, format, *args):
        print(f"[penalty-sidecar] {self.address_string()} - {format % args}", flush=True)


if __name__ == "__main__":
    server = ThreadingHTTPServer((HOST, PORT), SidecarHandler)
    print(f"Penalty Sidecar listening on http://{HOST}:{PORT}", flush=True)
    server.serve_forever()
