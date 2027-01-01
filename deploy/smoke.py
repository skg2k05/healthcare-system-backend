"""Exercise the local Compose installation using disposable synthetic records."""
import json
import os
import secrets
from concurrent.futures import ThreadPoolExecutor
from datetime import date, timedelta
from urllib.error import HTTPError
from urllib.request import Request, urlopen


def request(path, payload=None, token=None, method=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    body = json.dumps(payload).encode() if payload is not None else None
    req = Request("http://127.0.0.1:8080/api/" + path, body, headers, method=method)
    try:
        with urlopen(req, timeout=15) as response:
            return response.status, json.load(response)
    except HTTPError as error:
        if error.code == 409:
            return error.code, None
        raise


def account(name):
    return dict(name=name, email=secrets.token_hex(8) + "@example.org", password=secrets.token_hex(16))


admin = request("auth/login", dict(email=os.environ["ADMIN_EMAIL"], password=os.environ["ADMIN_PASSWORD"]))[1]["token"]
profile = account("Test doctor")
doctor = request("admin/doctors", dict(**profile, specialization="Neurology"), admin)[1]
doctor_token = request("auth/login", profile)[1]["token"]
patient = request("auth/register", account("Test patient"))[1]["token"]
day = date.today() + timedelta(days=3)
slots = f"doctors/{doctor['id']}/slots?date={day}"
start = request(slots, token=patient)[1][0]
booking = dict(doctorId=doctor["id"], appointmentDate=start)
with ThreadPoolExecutor(max_workers=4) as pool:
    results = list(pool.map(lambda _: request("appointments", booking, patient), range(4)))
assert sorted(status for status, _ in results) == [201, 409, 409, 409]
assert start not in request(slots, token=patient)[1]
visit = request("appointments/doctor/my", token=doctor_token)[1]["content"][0]
updated = request(f"appointments/{visit['id']}/status", {"status": "COMPLETED"}, doctor_token, "PATCH")
assert updated[1]["status"] == "COMPLETED"
assert start not in request(slots, token=patient)[1]
print("Provisioning, availability, concurrent booking and doctor completion passed.")
