"""Build NetworkCellAnalyzer.pptx from the Canva 'Company Service.pptx' template.

Replaces template placeholder text, duplicates the 3-card layout slide three
times to add visual proof slides (App Tabs, Multi-Device, Testing), reorders
slides into a logical narrative, and fixes the wrong slide-number decorations.
"""

import re
from copy import deepcopy

from pptx import Presentation

INPUT = "/Users/omarobeid/eece451app/NetworkCellAnalyzer/Company Service.pptx"
OUTPUT = "/Users/omarobeid/eece451app/NetworkCellAnalyzer/NetworkCellAnalyzer.pptx"


# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------
def each_paragraph(slide):
    for shape in slide.shapes:
        if not shape.has_text_frame:
            continue
        for para in shape.text_frame.paragraphs:
            yield para


def joined(para):
    return "".join(r.text for r in para.runs)


def set_paragraph(para, text):
    if not para.runs:
        return False
    para.runs[0].text = text
    for run in para.runs[1:]:
        run.text = ""
    return True


def replace_first(slide, old, new):
    target = old.strip()
    for para in each_paragraph(slide):
        if joined(para).strip() == target:
            return set_paragraph(para, new)
    return False


def replace_all(slide, old, new):
    target = old.strip()
    n = 0
    for para in each_paragraph(slide):
        if joined(para).strip() == target:
            if set_paragraph(para, new):
                n += 1
    return n


def replace_lorems(slide, replacements):
    idx = 0
    for para in each_paragraph(slide):
        if joined(para).strip().startswith("Lorem ipsum") and idx < len(replacements):
            set_paragraph(para, replacements[idx])
            idx += 1
    return idx


def set_notes(slide, text):
    slide.notes_slide.notes_text_frame.text = text


def strip_nav(slide):
    for tag in ["Contact", "About Us", "Service", "Home", "Ingoude Company"]:
        replace_all(slide, tag, "")


def duplicate_slide(prs, source_index):
    """Clone a slide (including image rels) and append it to the deck."""
    source = prs.slides[source_index]
    new_slide = prs.slides.add_slide(source.slide_layout)
    spTree = new_slide.shapes._spTree
    for shape in list(new_slide.shapes):
        spTree.remove(shape._element)

    # Copy non-layout, non-notes relationships and remember the new rIds
    rid_map = {}
    for rel in source.part.rels.values():
        if rel.reltype.endswith("/slideLayout"):
            continue
        if rel.reltype.endswith("/notesSlide"):
            continue
        new_rid = new_slide.part.relate_to(rel.target_part, rel.reltype)
        rid_map[rel.rId] = new_rid

    embed_attr = "{http://schemas.openxmlformats.org/officeDocument/2006/relationships}embed"
    link_attr = "{http://schemas.openxmlformats.org/officeDocument/2006/relationships}link"

    for shape in source.shapes:
        new_el = deepcopy(shape._element)
        for elem in new_el.iter():
            for attr in (embed_attr, link_attr):
                old = elem.attrib.get(attr)
                if old and old in rid_map:
                    elem.attrib[attr] = rid_map[old]
        spTree.append(new_el)
    return new_slide


def move_last_to(prs, target_index):
    sldIdLst = prs.slides._sldIdLst
    slides = list(sldIdLst)
    last = slides[-1]
    sldIdLst.remove(last)
    sldIdLst.insert(target_index, last)


def fix_slide_number(slide, number):
    """Replace the first '0X' or 'NN' decoration paragraph with the right number."""
    label = f"{number:02d}"
    for para in each_paragraph(slide):
        text = joined(para).strip()
        if re.fullmatch(r"\d{2}", text):
            set_paragraph(para, label)
            return True
    return False


# ---------------------------------------------------------------------------
prs = Presentation(INPUT)
slides = list(prs.slides)
assert len(slides) == 12

# === Phase 1: edit the original 12 slides ====================================

# Slide 1: Title
set_notes(
    slides[0],
    "Demo plan: open admin dashboard at "
    "https://cdfd-91-197-47-134.ngrok-free.app/admin in a browser. Then run the "
    "APK on phone(s) — login as different users to show multi-device.",
)

# Slide 4: Objectives — broaden 4G to 4G/5G
replace_first(
    slides[3],
    "Display Detailed 2G/3G/4G Network Data",
    "Display 2G/3G/4G/5G Live Network Data",
)

# Slide 5: System Architecture
replace_lorems(slides[4], [
    "Python Flask REST API with bearer-token authentication. Endpoints for register, login, sample ingest, and 5 stats queries. Werkzeug password hashing.",
    "Cloud-hosted MySQL on Railway. Stores users, devices, sessions, and cell samples. Schema auto-migrates on boot. Survives restarts and redeploys.",
    "Three-tab Material UI: Live (current cell), Stats (date-filtered analytics), History (paginated log). Plus a web admin dashboard at /admin.",
])
replace_all(slides[4], "Service 01", "Component")
set_notes(
    slides[4],
    "Architecture: Android client posts every 10s to Flask. Flask is auth-gated "
    "and writes to MySQL on Railway. Web admin dashboard reads from the same DB "
    "so all phones show up centrally.",
)

# Slide 6: App Features — repurposed 3 stat boxes
replace_first(slides[5], "Data In 2021", "Network Generations")
replace_first(slides[5], "Data In 2022", "Sampling Cadence")
replace_first(slides[5], "Data In 2023", "Devices Supported")
replace_first(slides[5], "75%", "4")
replace_first(slides[5], "89%", "10s")
replace_first(slides[5], "44%", "∞")
set_notes(
    slides[5],
    "Headline numbers: 4 generations supported (2G/3G/4G/5G), 10s default sample "
    "interval (10–60s slider), unlimited concurrent devices.",
)

# Slide 7: How It Works
replace_first(slides[6], "Service 01", "Step 1 · Sample")
replace_first(slides[6], "Service 02", "Step 2 · Authenticate & Send")
replace_first(slides[6], "Service 03", "Step 3 · Store & Analyze")
replace_lorems(slides[6], [
    "A foreground service queries TelephonyManager every 10s (slider 10–60s). Captures operator, signal, SINR, frequency band, and cell ID across 2G/3G/4G/5G.",
    "Each device authenticates at login and receives a bearer token. Retrofit/OkHttp sends samples to /api/samples over HTTPS — login persists across app restarts.",
    "Flask validates the token and writes to MySQL. Five aggregation endpoints answer the Stats tab; History endpoint pages up to 500 rows joined to user/device.",
])
set_notes(
    slides[6],
    "End-to-end pipeline: TelephonyManager → JSON → bearer-auth POST → MySQL on "
    "Railway → SQL aggregation → JSON response → Material UI charts.",
)

# Slide 8: Technologies Used
strip_nav(slides[7])
replace_first(slides[7], "Service 01", "Frontend (Android)")
replace_first(slides[7], "Service 02", "Backend (Flask)")
replace_first(slides[7], "Service 03", "Infrastructure")
replace_lorems(slides[7], [
    "Java · Retrofit · OkHttp · Gson · Material 3 · Foreground service · DataBinding · Custom tabbed layout with live notifications.",
    "Python 3.13 · Flask · SQLAlchemy · PyMySQL · Werkzeug password hashing · gunicorn. Bearer-token sessions. Server-rendered admin page with 10s auto-refresh.",
    "MySQL on Railway · GitHub-driven CI/CD · ngrok HTTPS tunnel for demo. All API traffic over TLS.",
])
set_notes(slides[7], "Native Android, Python REST API, cloud DB.")

# Slide 9: Statistics & Analytics
strip_nav(slides[8])
replace_first(slides[8], "About Data", "Five Live Endpoints")
replace_first(
    slides[8],
    "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor "
    "incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis "
    "nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. "
    "Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore "
    "eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident",
    "The Stats tab is powered by five aggregation endpoints: connectivity by "
    "operator, connectivity by network type, average signal by network type, "
    "average signal by device, and average SINR by network type. Every query is "
    "filterable by date range and supports two scopes — 'mine' for this device "
    "or 'all' for the whole fleet. The History tab pages up to 500 samples joined "
    "to user and device. The /admin dashboard surfaces device presence with a "
    "30-second online window.",
)
replace_first(slides[8], "Learn More", "[ Insert Stats Screenshot ]")
set_notes(
    slides[8],
    "Show: open Stats tab, pick today's date, point out operator and network-type "
    "breakdowns add to 100%. Then open /admin in a browser.",
)

# Slide 10: Challenges
strip_nav(slides[9])
replace_first(slides[9], "Data 01", "SINR availability")
replace_first(slides[9], "Data 02", "Background sampling")
replace_first(slides[9], "Data 03", "Multi-device auth")
replace_first(slides[9], "Data 04", "MySQL NULL ordering")
replace_first(slides[9], "Data 05", "Network switching")
replace_first(slides[9], "Data 06", "Cloud deployment")
replace_lorems(slides[9], [
    "SINR is unavailable on 3G and patchy on older 4G chipsets. Solution: render 'N/A' instead of 0, with a tooltip 'not applicable for this network'. Stats endpoints filter null SINR rows so averages stay honest.",
    "Bearer-token auth scopes each session to (user, device) so phones don't collide on shared accounts. PostgreSQL-style 'NULLS LAST' ordering broke on MySQL — patched with a portable IS NULL trick. requestCellInfoUpdate fallback handles getAllCellInfo nulls during 2G↔5G transitions.",
])
set_notes(slides[9], "Lean into MySQL/auth — they show systems thinking.")

# Slide 11: Limitations & Future Work
strip_nav(slides[10])
replace_first(slides[10], "Limitations", "Limitations & Future Work")
replace_first(slides[10], "Service 01", "Real-time push")
replace_first(slides[10], "Service 02", "TLS pinning")
replace_first(slides[10], "Service 03", "Geo heatmap")
replace_lorems(slides[10], [
    "Stats refresh on tab switch, not push. WebSocket or Server-Sent Events would deliver live charts during rapid network switches.",
    "Production deploys need certificate pinning to defeat MITM on captive-portal WiFi. Out of scope for an academic prototype.",
    "Each sample carries a cell ID — combining with crowdsourced tower coordinates would render a coverage heatmap on a map view.",
])
replace_first(slides[10], "Company Data 01", "Demo Coverage")
replace_first(slides[10], "Company Data 02", "API Endpoints")
replace_first(slides[10], "Company Data 03", "UI Tabs")
replace_first(slides[10], "90%", "100%")
replace_first(slides[10], "55%", "9")
replace_first(slides[10], "86%", "3")
set_notes(slides[10], "Be honest about scope.")

# Slide 12: Thank You
strip_nav(slides[11])
replace_first(slides[11], "www.reallygreatsite.com", "EECE 451 · Spring 2026")
replace_first(
    slides[11],
    "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor "
    "incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis "
    "nostrud exercitation ullamco laboris nisi ut aliquip ",
    "Live demo, source code, and deployment available on request. Questions welcome.",
)
set_notes(slides[11], "If time allows: register a fresh user during Q&A.")

# === Phase 2: duplicate slide 7 (3-card layout) into 3 new slides ============
# Source after edits: title='How it works ?', cards labelled Step 1/2/3 with bodies.

# --- New slide A: App Tabs Walkthrough ---
app_tabs = duplicate_slide(prs, 6)
replace_first(app_tabs, "How it works ?", "Three-Tab Material UI")
replace_first(app_tabs, "Step 1 · Sample", "Live Tab")
replace_first(app_tabs, "Step 2 · Authenticate & Send", "Stats Tab")
replace_first(app_tabs, "Step 3 · Store & Analyze", "History Tab")
replace_first(
    app_tabs,
    "A foreground service queries TelephonyManager every 10s (slider 10–60s). Captures operator, signal, SINR, frequency band, and cell ID across 2G/3G/4G/5G.",
    "Current cell at a glance: operator, network type, signal in dBm, SINR, frequency band, and cell ID. Live monitoring pill toggles sampling. [ Insert Live Tab Screenshot ]",
)
replace_first(
    app_tabs,
    "Each device authenticates at login and receives a bearer token. Retrofit/OkHttp sends samples to /api/samples over HTTPS — login persists across app restarts.",
    "Date picker, operator/network-type breakdowns, average signal by type and device, average SINR by type. Scope toggle: 'mine' or 'all' devices. [ Insert Stats Screenshot ]",
)
replace_first(
    app_tabs,
    "Flask validates the token and writes to MySQL. Five aggregation endpoints answer the Stats tab; History endpoint pages up to 500 rows joined to user/device.",
    "Scrollable log of up to 500 samples. Each row: timestamp, operator, network type, signal, cell ID. Filterable by date range. [ Insert History Tab Screenshot ]",
)
set_notes(
    app_tabs,
    "Walk through all three tabs on the phone live. Mention Material 3 design "
    "and that the bottom monitoring pill toggles the foreground sampling service.",
)
move_last_to(prs, 6)  # place after App Features (index 5), before How It Works

# --- New slide B: Multi-Device Support ---
multi = duplicate_slide(prs, 7)  # original "How It Works" is now at index 7
replace_first(multi, "How it works ?", "Multi-Device in Action")
replace_first(multi, "Step 1 · Sample", "Per-User Sessions")
replace_first(multi, "Step 2 · Authenticate & Send", "Per-Device Tracking")
replace_first(multi, "Step 3 · Store & Analyze", "Admin Dashboard")
replace_first(
    multi,
    "A foreground service queries TelephonyManager every 10s (slider 10–60s). Captures operator, signal, SINR, frequency band, and cell ID across 2G/3G/4G/5G.",
    "Each user registers once, then logs in from any phone. Bearer tokens are scoped to (user, device) so simultaneous logins don't collide.",
)
replace_first(
    multi,
    "Each device authenticates at login and receives a bearer token. Retrofit/OkHttp sends samples to /api/samples over HTTPS — login persists across app restarts.",
    "MAC address and Android ID identify the hardware. last_seen timestamps reveal which devices are live; first_seen records when they joined the fleet.",
)
replace_first(
    multi,
    "Flask validates the token and writes to MySQL. Five aggregation endpoints answer the Stats tab; History endpoint pages up to 500 rows joined to user/device.",
    "Web /admin page lists every device with its user, IP, MAC, last-seen, and online status. Auto-refreshes every 10s. [ Insert Admin Dashboard Screenshot ]",
)
set_notes(
    multi,
    "Show: open admin in browser; have second phone log in mid-presentation; "
    "device count goes up live without a refresh.",
)
move_last_to(prs, 8)  # right after App Tabs slide

# --- New slide C: Testing Scenarios ---
testing = duplicate_slide(prs, 7)  # use the same How It Works template
replace_first(testing, "How it works ?", "Tested Across Networks")
replace_first(testing, "Step 1 · Sample", "3G — SINR Unavailable")
replace_first(testing, "Step 2 · Authenticate & Send", "4G — Full Telemetry")
replace_first(testing, "Step 3 · Store & Analyze", "Network Switching")
replace_first(
    testing,
    "A foreground service queries TelephonyManager every 10s (slider 10–60s). Captures operator, signal, SINR, frequency band, and cell ID across 2G/3G/4G/5G.",
    "Touch on 3G: -24 dBm, band 4 (1700/2100 AWS, UARFCN 3025). SINR rendered as 'N/A · Not applicable for 3G'. No crash, no zero-fill. [ Insert 3G Screenshot ]",
)
replace_first(
    testing,
    "Each device authenticates at login and receives a bearer token. Retrofit/OkHttp sends samples to /api/samples over HTTPS — login persists across app restarts.",
    "Touch on 4G: -98 dBm, SINR 0.7 dB (Available), band 3 (1800 MHz). All six fields displayed end-to-end. [ Insert 4G Screenshot ]",
)
replace_first(
    testing,
    "Flask validates the token and writes to MySQL. Five aggregation endpoints answer the Stats tab; History endpoint pages up to 500 rows joined to user/device.",
    "During 4G→3G handover: signal shows 'Awaiting data…', SINR returns to N/A, band/cell ID render placeholders until the next reading. No stale-data UI bug. [ Insert Switching Screenshot ]",
)
set_notes(
    testing,
    "These were real test scenarios from development. The 3G case proved the "
    "N/A handling; 4G proved end-to-end SINR; the switching case validated UX "
    "during radio transitions.",
)
move_last_to(prs, 11)  # before Challenges (Stats Analytics is at 10, Challenges at 11)

# === Phase 3: fix slide-number decorations (template had wrong values) =======
for i, slide in enumerate(prs.slides, start=1):
    fix_slide_number(slide, i)

prs.save(OUTPUT)

# Print final ordering
print("Slide order after build:")
for i, slide in enumerate(prs.slides, start=1):
    titles = []
    for para in each_paragraph(slide):
        text = joined(para).strip()
        if text and len(text) > 4 and len(text) < 60:
            titles.append(text)
            if len(titles) >= 1:
                break
    print(f"  {i:>2}. {titles[0] if titles else '(no title)'}")
print(f"\nsaved: {OUTPUT}")
