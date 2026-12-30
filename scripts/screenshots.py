"""Capture real browser screenshots against a running stack.
Install: pip install playwright && playwright install chromium
Run: python scripts/screenshots.py
"""
from pathlib import Path
import os
from playwright.sync_api import sync_playwright
base=os.getenv("WEB_URL","http://localhost:3000")
out=Path("docs/screenshots");out.mkdir(parents=True,exist_ok=True)
with sync_playwright() as p:
    browser=p.chromium.launch()
    for name,viewport in [("desktop",{"width":1440,"height":1000}),("mobile",{"width":390,"height":844})]:
        page=browser.new_page(viewport=viewport,device_scale_factor=1)
        page.goto(base,wait_until="networkidle")
        page.locator(".product").first.wait_for(timeout=60000)
        page.screenshot(path=out/(name+".png"),full_page=True)
        page.close()
    browser.close()
