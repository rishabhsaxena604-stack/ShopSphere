#!/usr/bin/env python3
"""Actual browser checkout + admin smoke. Start the real stack first.
Install: pip install playwright && playwright install chromium.
Set WEB_URL and DEMO_ADMIN_PASSWORD for non-default local configuration.
No API interception or mock responses.
"""
import os, uuid
from pathlib import Path
from playwright.sync_api import sync_playwright

base = os.getenv("WEB_URL", "http://localhost:3000").rstrip("/")
out = Path("docs/screenshots")
out.mkdir(parents=True, exist_ok=True)
with sync_playwright() as p:
    browser = p.chromium.launch()
    page = browser.new_page(viewport={"width":1440,"height":950})
    errors = []
    page.on("pageerror", lambda error: errors.append(str(error)))
    page.goto(base, wait_until="networkidle")
    page.locator(".product").first.wait_for(timeout=30000)
    page.screenshot(path=out/"desktop.png", full_page=True)
    page.goto(base+"/#/register")
    page.get_by_label("Name").fill("Browser Test")
    page.get_by_label("Email").fill(f"browser-{uuid.uuid4()}@example.test")
    page.get_by_label("Password").fill("BrowserTest123!")
    page.get_by_role("button",name="Create account").click()
    page.wait_for_url("**/#/")
    page.locator(".product").first.get_by_title("Add to bag").click()
    page.get_by_text("Added to your bag").wait_for()
    page.goto(base+"/#/cart")
    page.get_by_role("button", name="Secure checkout").wait_for()
    page.screenshot(path=out/"cart.png", full_page=True)
    page.get_by_role("button", name="Secure checkout").click()
    page.get_by_placeholder("Full shipping address").fill("Demo address, Pune 411001")
    page.screenshot(path=out/"checkout.png", full_page=True)
    page.get_by_role("button", name="Place order").click()
    page.wait_for_url("**/#/orders/*")
    page.locator(".pill").filter(has_text="CONFIRMED").wait_for(timeout=30000)
    page.screenshot(path=out/"confirmed-order.png", full_page=True)
    page.goto(base+"/#/orders")
    page.locator(".order-row").first.wait_for()
    admin = browser.new_page(viewport={"width":1440,"height":950})
    admin.on("pageerror", lambda error: errors.append(str(error)))
    admin.goto(base+"/#/login")
    admin.get_by_label("Email").fill("admin@shopsphere.local")
    admin.get_by_label("Password").fill(os.getenv("DEMO_ADMIN_PASSWORD", "AdminDemo123!"))
    admin.get_by_role("button",name="Sign in").click()
    admin.wait_for_url("**/#/admin")
    admin.locator(".stats").wait_for()
    admin.screenshot(path=out/"admin-dashboard.png", full_page=True)
    admin.get_by_role("button",name="Inventory",exact=True).click()
    admin.locator("tbody tr").first.wait_for()
    admin.screenshot(path=out/"admin-inventory.png", full_page=True)
    mobile = browser.new_page(viewport={"width":390,"height":844})
    mobile.goto(base,wait_until="networkidle")
    mobile.locator(".product").first.wait_for()
    assert not mobile.evaluate("document.documentElement.scrollWidth>innerWidth")
    mobile.screenshot(path=out/"mobile.png", full_page=True)
    assert not errors, errors
    print("PASS: real browser storefront, customer registration, cart, checkout, confirmed order, order history, admin analytics/inventory, mobile layout.")
    browser.close()
