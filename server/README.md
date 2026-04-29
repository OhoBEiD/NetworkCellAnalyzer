# Network Cell Analyzer — Server

Flask + MySQL backend for the Android client.

## 1. Install MySQL & create the database

macOS:
```bash
brew install mysql
brew services start mysql
mysql_secure_installation     # set a root password
mysql -u root -p < schema.sql
```

The schema script creates `network_cell_analyzer` and all tables.

## 2. Install Python deps

```bash
cd server
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
```

## 3. Configure & run

```bash
export DATABASE_URL='mysql+pymysql://root:YOUR_PASSWORD@127.0.0.1:3306/network_cell_analyzer'
python app.py
```

Server binds `0.0.0.0:5050`. From the **Android emulator**, reach it at
`http://10.0.2.2:5050/`. The Android app's `BASE_URL` is already set to that.

Admin page: open `http://localhost:5050/admin` in your browser. It auto-refreshes every 10 s.

## API summary

| Method | Path | Auth | Body / query |
|---|---|---|---|
| POST | `/api/register` | — | `{username, password}` |
| POST | `/api/login` | — | `{username, password, android_id, mac_address}` → `{token, device_id}` |
| POST | `/api/samples` | Bearer | `{samples: [{operator, network_type, signal_dbm, sinr_db, frequency_band, cell_id, sample_time}]}` |
| GET  | `/api/me/latest` | Bearer | — |
| GET  | `/api/stats/connectivity-by-operator` | Bearer | `?start=ISO&end=ISO&scope=mine|all` |
| GET  | `/api/stats/connectivity-by-network-type` | Bearer | same |
| GET  | `/api/stats/avg-signal-by-network-type` | Bearer | same |
| GET  | `/api/stats/avg-signal-by-device` | Bearer | `?start=ISO&end=ISO` |
| GET  | `/api/stats/avg-sinr-by-network-type` | Bearer | same |
| GET  | `/admin` | — | HTML |

`scope=mine` aggregates samples for the logged-in device only;
`scope=all` aggregates across every device. Default is `mine`.

A device is shown as **online** in the admin if its `last_seen` is within
the last 30 s (i.e. it sent a sample or logged in recently).
