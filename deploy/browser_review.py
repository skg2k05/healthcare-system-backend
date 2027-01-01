"""Review the local demo or disposable Compose stack. Never run against patient data."""
import os
import secrets
from datetime import date, timedelta
from pathlib import Path

from playwright.sync_api import expect, sync_playwright


def review(page):
    output = Path("review-frames")
    output.mkdir(exist_ok=True)

    def capture(name):
        page.screenshot(path=output / f"{name}.png", animations="disabled")

    def sign_in(email, password):
        page.get_by_label("Email", exact=True).fill(email)
        page.get_by_label("Password", exact=True).fill(password)
        page.locator("form button").click()

    key = secrets.token_hex(4)
    doctor = f"Dr. Rivera {key}"
    doctor_email = f"doctor-{key}@example.org"
    patient = f"patient-{key}@example.org"
    password = secrets.token_hex(16)
    day = (date.today() + timedelta(days=5)).isoformat()
    page.goto("http://127.0.0.1:" + os.environ.get("REVIEW_PORT", "8080"))
    sign_in(os.environ["ADMIN_EMAIL"], os.environ["ADMIN_PASSWORD"])
    page.get_by_label("Full name").fill(doctor)
    page.get_by_label("Specialty").fill("Cardiology")
    page.get_by_label("Email", exact=True).fill(doctor_email)
    page.get_by_label("Password", exact=True).fill(password)
    page.get_by_text("Add doctor", exact=True).click()
    shift = page.locator("form.shift").filter(has_text=doctor)
    shift.get_by_label("Start hour").fill("11")
    shift.get_by_text("Save hours").click()
    expect(page.get_by_role("status")).to_contain_text("Schedule saved")
    shift.scroll_into_view_if_needed()
    capture("01-schedule")
    page.get_by_text("Logout").click()

    page.get_by_text("Create a patient account").click()
    page.get_by_label("Name", exact=True).fill("Demo Patient")
    sign_in(patient, password)
    page.locator("select").select_option(label=doctor + " · Cardiology")
    page.get_by_label("Visit date").fill(day)
    slots = page.locator(".slots button")
    expect(slots).to_have_count(12)
    expect(slots.first).to_have_text("11:00")
    slots.first.click()
    capture("02-select")
    page.get_by_text("Confirm Booking").click()
    visit = page.locator("article").filter(has_text=doctor)
    expect(visit).to_contain_text("BOOKED")
    capture("03-booked")
    page.get_by_text("Logout").click()

    sign_in(doctor_email, password)
    row = page.locator("article").filter(has_text=patient)
    expect(row).to_contain_text("BOOKED")
    capture("04-doctor")
    row.get_by_text("Mark Completed").click()
    expect(row).to_contain_text("COMPLETED")
    capture("05-completed")
    page.get_by_text("Logout").click()

    sign_in(patient, password)
    expect(visit).to_contain_text("COMPLETED")
    expect(visit.get_by_role("button")).to_have_count(0)
    capture("06-patient")
    print("Schedule, booking, doctor completion and patient confirmation passed.")


if __name__ == "__main__":
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(executable_path=os.getenv("CHROME_PATH"))
        review(browser.new_page(viewport={"width": 1240, "height": 900}))
        browser.close()
