# Network Cell Analyzer

EECE 451 — Distributed cellular-network measurement platform.

The Android app reads serving-cell data (operator, network type, signal
strength, SINR, frequency band, cell ID) from 2G GSM, 3G WCDMA, 4G LTE
(plus 5G NR) base stations and uploads it every 10 seconds to a Flask
backend. The backend stores the history in MySQL and serves both
date-ranged statistics back to the app and a centralized admin dashboard.

```
                    ┌────────────────────────────────────────┐
                    │  Flask + SQLAlchemy (server/app.py)    │
                    │  binds 0.0.0.0:5050                    │
   POST /api/login  │                                        │
   POST /api/samples│   ┌───────────┐    ┌──────────────┐    │  GET /admin
   GET  /api/stats/*│   │ /api/...  │    │   MySQL      │    │ ──────────►  Browser
        ▲           │   │ endpoints │◄──►│ network_cell_│    │
        │           │   └───────────┘    │   analyzer   │    │
        │           │                    └──────────────┘    │
        │           └────────────────────────────────────────┘
        │                            ▲
        │ Bearer token               │ http://10.0.2.2:5050
        │                            │
   ┌────┴───────────────────┐  ┌─────┴─────────────────────────────────┐
   │ CellSamplerService     │  │ Android emulator (Pixel/whatever)     │
   │  every 10 s            │  │                                       │
   │  → POST /api/samples   │  │  LoginActivity → MainActivity         │
   └────────────────────────┘  │       │            │                  │
                               │       │            └─► StatsActivity  │
                               └───────┴──────────────────────────────┘
```

## Demo credentials

After seeding the database (step 4 below), log in with:

| Username | Password |
|---|---|
| `demo`   | `demo`   |

You can also tap **"Need an account? Register"** on the login screen to
create your own account.

## Running it from scratch

### 1. Server-side dependencies (one time)

```bash
brew install mysql           # macOS
brew services start mysql
mysql_secure_installation    # set a root password (e.g. "root")
```

### 2. Create the database and tables

```bash
mysql -u root -p < server/schema.sql
```

### 3. Set up the Python environment

```bash
cd server
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
```

### 4. Configure DB URL and seed the demo user

```bash
export DATABASE_URL='mysql+pymysql://root:YOUR_PASSWORD@127.0.0.1:3306/network_cell_analyzer'
python seed.py
```

### 5. Start the server

```bash
python app.py
```

The Flask server now binds `0.0.0.0:5050`. Visit
<http://localhost:5050/admin> in your browser — it auto-refreshes every
10 s and shows online/offline devices, IP, MAC, first/last seen, and total
sample count.

### 6. Run the Android client

1. Open this project in Android Studio.
2. Start any modern emulator (API 24+, e.g. Pixel 6 / API 34).
3. Run the `app` configuration.
4. Grant **Phone state**, **Location**, and **Notifications** permissions
   when prompted.
5. Log in with `demo` / `demo`.

The app will immediately start the foreground sampler service (visible as
a persistent notification "Sampling cell every 10 s..."). The live cell
card refreshes every 10 s with `Operator`, `Network Type`, `Signal`,
`SINR`, `Frequency Band`, `Cell ID`, and `Timestamp`.

> **Why `10.0.2.2`?** That's the Android emulator's alias for the host
> machine's loopback. `localhost` inside the emulator points at the
> emulator itself, not your Mac. If you switch to a real device on the
> same Wi-Fi, edit `BASE_URL` in
> `app/src/main/java/com/example/networkcellanalyzer/api/ApiClient.java`
> to your laptop's LAN IP (e.g. `http://192.168.1.42:5050/`).

## Statistics screen

Tap **Stats** on the main screen. Pick a date range and toggle between
**My device** and **All devices**. Five sections render:

- Connectivity by operator (samples per operator, %)
- Connectivity by network type (2G / 3G / 4G / 5G mix, %)
- Average signal by network type (dBm)
- Average SINR by network type (dB)
- Average signal by device — always cross-device, useful for the demo

Each section shows the sample count in the range so an empty result is
clearly "no data" rather than a server error.

## Unique touches we added

- **Reactive wave background** — wave amplitude and speed scale with live
  signal strength. Strong signal = calm waves. Weak signal = choppy.
- **Halo cards** — the Signal and SINR cards have an animated colored
  border that morphs green → amber → red as readings change.
- **Pulsing upload dot** — a small green dot ripples once each time a
  sample successfully uploads, plus a "✓ uploaded N s ago" line.
- **Animated network-type pill** — colored pill that smoothly transitions
  tint when the network type changes (5G violet, 4G blue, 3G purple,
  2G amber).

## Project layout

```
NetworkCellAnalyzer/
├── server/                    # Flask backend
│   ├── app.py                 # routes + SQLAlchemy models
│   ├── seed.py                # creates demo user
│   ├── schema.sql             # MySQL DDL
│   ├── requirements.txt
│   ├── README.md              # API reference
│   └── templates/admin.html   # admin dashboard
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/example/networkcellanalyzer/
│   │   ├── LoginActivity.java
│   │   ├── RegisterActivity.java
│   │   ├── MainActivity.java
│   │   ├── StatsActivity.java
│   │   ├── CellSamplerService.java   # 10 s foreground uploader
│   │   ├── AnimatedWaveBackground.java
│   │   ├── api/                       # Retrofit client + DTOs
│   │   ├── cell/                      # CellCollector + band lookups
│   │   ├── ui/                        # HaloCardDrawable, PulseDotView
│   │   └── util/                      # DeviceIds, Iso8601
│   └── res/                           # layouts, drawables, colors
├── docs/superpowers/specs/            # design notes
└── README.md                          # you're reading it
```

## Screenshots

> _(add to your final report)_
> - Login screen
> - Main screen showing live cell info + reactive waves
> - Stats screen with date range applied
> - `/admin` dashboard in browser with two devices online
