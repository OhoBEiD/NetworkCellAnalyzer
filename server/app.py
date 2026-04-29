"""Network Cell Analyzer — Flask + MySQL backend.

Run:
    pip install -r requirements.txt
    mysql -u root -p < schema.sql
    export DATABASE_URL='mysql+pymysql://root:YOUR_PASSWORD@127.0.0.1:3306/network_cell_analyzer'
    python app.py

The Android emulator reaches this server at http://10.0.2.2:5050/.
"""

import os
import secrets
from datetime import datetime, timedelta
from functools import wraps

from dateutil import parser as date_parser
from flask import Flask, jsonify, render_template, request
from flask_sqlalchemy import SQLAlchemy
from sqlalchemy import func
from werkzeug.security import check_password_hash, generate_password_hash

app = Flask(__name__)


def _normalize_db_url(url: str) -> str:
    """Railway/Heroku hand out `mysql://...` — SQLAlchemy needs the `+pymysql` driver hint."""
    if url.startswith("mysql://"):
        return "mysql+pymysql://" + url[len("mysql://"):]
    return url


app.config["SQLALCHEMY_DATABASE_URI"] = _normalize_db_url(
    os.environ.get(
        "DATABASE_URL",
        "mysql+pymysql://root:root@127.0.0.1:3306/network_cell_analyzer",
    )
)
app.config["SQLALCHEMY_TRACK_MODIFICATIONS"] = False
app.config["JSON_SORT_KEYS"] = False

db = SQLAlchemy(app)


# ---------- models ----------
class User(db.Model):
    __tablename__ = "users"
    id = db.Column(db.Integer, primary_key=True)
    username = db.Column(db.String(64), unique=True, nullable=False)
    password_hash = db.Column(db.String(255), nullable=False)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)


class Device(db.Model):
    __tablename__ = "devices"
    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    android_id = db.Column(db.String(64), nullable=False)
    mac_address = db.Column(db.String(32))
    last_ip = db.Column(db.String(64))
    last_seen = db.Column(db.DateTime)
    first_seen = db.Column(db.DateTime, default=datetime.utcnow)
    __table_args__ = (db.UniqueConstraint("user_id", "android_id", name="uniq_user_android"),)


class Session(db.Model):
    __tablename__ = "sessions"
    token = db.Column(db.String(64), primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    device_id = db.Column(db.Integer, db.ForeignKey("devices.id"))
    created_at = db.Column(db.DateTime, default=datetime.utcnow)


class CellSample(db.Model):
    __tablename__ = "cell_samples"
    id = db.Column(db.BigInteger, primary_key=True)
    device_id = db.Column(db.Integer, db.ForeignKey("devices.id"), nullable=False)
    operator = db.Column(db.String(64))
    network_type = db.Column(db.String(32), nullable=False)
    signal_dbm = db.Column(db.Integer)
    sinr_db = db.Column(db.Float)
    frequency_band = db.Column(db.String(32))
    cell_id = db.Column(db.String(64))
    sample_time = db.Column(db.DateTime, nullable=False)
    received_at = db.Column(db.DateTime, default=datetime.utcnow)


# ---------- helpers ----------
def client_ip():
    fwd = request.headers.get("X-Forwarded-For")
    return fwd.split(",")[0].strip() if fwd else request.remote_addr


def auth_required(fn):
    @wraps(fn)
    def wrapper(*args, **kwargs):
        header = request.headers.get("Authorization", "")
        token = header[7:] if header.startswith("Bearer ") else None
        if not token:
            return jsonify(error="missing token"), 401
        session = db.session.get(Session, token)
        if not session:
            return jsonify(error="invalid token"), 401
        request.session_obj = session
        return fn(*args, **kwargs)

    return wrapper


def parse_range():
    """Read ?start=ISO&end=ISO (defaults: last 24h)."""
    end_raw = request.args.get("end")
    start_raw = request.args.get("start")
    end = date_parser.isoparse(end_raw) if end_raw else datetime.utcnow()
    start = date_parser.isoparse(start_raw) if start_raw else end - timedelta(days=1)
    return start, end


def percentages(rows):
    total = sum(r[1] for r in rows) or 1
    return [{"key": r[0] or "Unknown", "samples": int(r[1]), "percent": round(r[1] * 100.0 / total, 2)} for r in rows]


# ---------- auth ----------
@app.post("/api/register")
def register():
    body = request.get_json(force=True, silent=True) or {}
    username = (body.get("username") or "").strip()
    password = body.get("password") or ""
    if not username or len(password) < 4:
        return jsonify(error="username and password (>=4 chars) required"), 400
    if User.query.filter_by(username=username).first():
        return jsonify(error="username taken"), 409
    user = User(username=username, password_hash=generate_password_hash(password))
    db.session.add(user)
    db.session.commit()
    return jsonify(id=user.id, username=user.username), 201


@app.post("/api/login")
def login():
    body = request.get_json(force=True, silent=True) or {}
    username = (body.get("username") or "").strip()
    password = body.get("password") or ""
    android_id = (body.get("android_id") or "").strip()
    mac_address = (body.get("mac_address") or "").strip()
    user = User.query.filter_by(username=username).first()
    if not user or not check_password_hash(user.password_hash, password):
        return jsonify(error="bad credentials"), 401

    device = None
    if android_id:
        device = Device.query.filter_by(user_id=user.id, android_id=android_id).first()
        if not device:
            device = Device(user_id=user.id, android_id=android_id)
            db.session.add(device)
        device.mac_address = mac_address or device.mac_address
        device.last_ip = client_ip()
        device.last_seen = datetime.utcnow()
        db.session.flush()

    token = secrets.token_hex(24)
    db.session.add(Session(token=token, user_id=user.id, device_id=device.id if device else None))
    db.session.commit()
    return jsonify(token=token, user_id=user.id, device_id=device.id if device else None)


# ---------- ingest ----------
@app.post("/api/samples")
@auth_required
def post_samples():
    sess = request.session_obj
    if sess.device_id is None:
        return jsonify(error="login did not register a device"), 400
    body = request.get_json(force=True, silent=True) or {}
    items = body.get("samples") or [body]

    device = db.session.get(Device, sess.device_id)
    device.last_ip = client_ip()
    device.last_seen = datetime.utcnow()

    inserted = 0
    for item in items:
        ts_raw = item.get("sample_time")
        ts = date_parser.isoparse(ts_raw) if ts_raw else datetime.utcnow()
        db.session.add(
            CellSample(
                device_id=sess.device_id,
                operator=item.get("operator"),
                network_type=item.get("network_type") or "Unknown",
                signal_dbm=item.get("signal_dbm"),
                sinr_db=item.get("sinr_db"),
                frequency_band=item.get("frequency_band"),
                cell_id=item.get("cell_id"),
                sample_time=ts,
            )
        )
        inserted += 1
    db.session.commit()
    return jsonify(inserted=inserted)


# ---------- stats ----------
def _device_filter(q, scope):
    """scope = 'mine' (only this device) | 'all'."""
    sess = request.session_obj
    if scope == "mine":
        return q.filter(CellSample.device_id == sess.device_id)
    return q


@app.get("/api/stats/connectivity-by-operator")
@auth_required
def stats_op():
    start, end = parse_range()
    scope = request.args.get("scope", "mine")
    q = db.session.query(CellSample.operator, func.count(CellSample.id)).filter(
        CellSample.sample_time.between(start, end)
    )
    q = _device_filter(q, scope).group_by(CellSample.operator)
    return jsonify(start=start.isoformat(), end=end.isoformat(), data=percentages(q.all()))


@app.get("/api/stats/connectivity-by-network-type")
@auth_required
def stats_nt():
    start, end = parse_range()
    scope = request.args.get("scope", "mine")
    q = db.session.query(CellSample.network_type, func.count(CellSample.id)).filter(
        CellSample.sample_time.between(start, end)
    )
    q = _device_filter(q, scope).group_by(CellSample.network_type)
    return jsonify(start=start.isoformat(), end=end.isoformat(), data=percentages(q.all()))


@app.get("/api/stats/avg-signal-by-network-type")
@auth_required
def stats_signal_nt():
    start, end = parse_range()
    scope = request.args.get("scope", "mine")
    q = db.session.query(CellSample.network_type, func.avg(CellSample.signal_dbm)).filter(
        CellSample.sample_time.between(start, end), CellSample.signal_dbm.isnot(None)
    )
    q = _device_filter(q, scope).group_by(CellSample.network_type)
    rows = [{"key": r[0] or "Unknown", "avg_dbm": round(float(r[1]), 2)} for r in q.all()]
    return jsonify(start=start.isoformat(), end=end.isoformat(), data=rows)


@app.get("/api/stats/avg-signal-by-device")
@auth_required
def stats_signal_dev():
    start, end = parse_range()
    rows = (
        db.session.query(Device.id, User.username, func.avg(CellSample.signal_dbm))
        .join(CellSample, CellSample.device_id == Device.id)
        .join(User, User.id == Device.user_id)
        .filter(CellSample.sample_time.between(start, end), CellSample.signal_dbm.isnot(None))
        .group_by(Device.id, User.username)
        .all()
    )
    data = [{"device_id": r[0], "username": r[1], "avg_dbm": round(float(r[2]), 2)} for r in rows]
    return jsonify(start=start.isoformat(), end=end.isoformat(), data=data)


@app.get("/api/stats/avg-sinr-by-network-type")
@auth_required
def stats_sinr_nt():
    start, end = parse_range()
    scope = request.args.get("scope", "mine")
    q = db.session.query(CellSample.network_type, func.avg(CellSample.sinr_db)).filter(
        CellSample.sample_time.between(start, end), CellSample.sinr_db.isnot(None)
    )
    q = _device_filter(q, scope).group_by(CellSample.network_type)
    rows = [{"key": r[0] or "Unknown", "avg_sinr_db": round(float(r[1]), 2)} for r in q.all()]
    return jsonify(start=start.isoformat(), end=end.isoformat(), data=rows)


@app.get("/api/samples")
@auth_required
def list_samples():
    start, end = parse_range()
    scope = request.args.get("scope", "mine")
    try:
        limit = int(request.args.get("limit", 200))
    except (TypeError, ValueError):
        limit = 200
    limit = max(1, min(limit, 1000))

    sess = request.session_obj
    q = (
        db.session.query(CellSample, Device, User)
        .join(Device, Device.id == CellSample.device_id)
        .join(User, User.id == Device.user_id)
        .filter(CellSample.sample_time.between(start, end))
    )
    if scope == "mine":
        q = q.filter(CellSample.device_id == sess.device_id)
    rows = q.order_by(CellSample.sample_time.desc()).limit(limit).all()

    data = [
        {
            "id": s.id,
            "sample_time": s.sample_time.isoformat(),
            "username": user.username,
            "device_id": dev.id,
            "operator": s.operator,
            "network_type": s.network_type,
            "signal_dbm": s.signal_dbm,
            "sinr_db": s.sinr_db,
            "frequency_band": s.frequency_band,
            "cell_id": s.cell_id,
        }
        for (s, dev, user) in rows
    ]
    return jsonify(start=start.isoformat(), end=end.isoformat(), limit=limit, data=data)


@app.get("/api/me/latest")
@auth_required
def my_latest():
    sess = request.session_obj
    sample = (
        CellSample.query.filter_by(device_id=sess.device_id)
        .order_by(CellSample.sample_time.desc())
        .first()
    )
    if not sample:
        return jsonify(sample=None)
    return jsonify(
        sample={
            "operator": sample.operator,
            "network_type": sample.network_type,
            "signal_dbm": sample.signal_dbm,
            "sinr_db": sample.sinr_db,
            "frequency_band": sample.frequency_band,
            "cell_id": sample.cell_id,
            "sample_time": sample.sample_time.isoformat(),
        }
    )


# ---------- admin ----------
@app.get("/admin")
def admin_page():
    cutoff = datetime.utcnow() - timedelta(seconds=30)
    devices = (
        db.session.query(Device, User.username)
        .join(User, User.id == Device.user_id)
        .order_by(Device.last_seen.desc().nullslast())
        .all()
    )
    rows = []
    online = 0
    for dev, username in devices:
        is_online = dev.last_seen is not None and dev.last_seen >= cutoff
        if is_online:
            online += 1
        rows.append(
            {
                "id": dev.id,
                "username": username,
                "android_id": dev.android_id,
                "mac": dev.mac_address or "—",
                "ip": dev.last_ip or "—",
                "first_seen": dev.first_seen.strftime("%Y-%m-%d %H:%M:%S") if dev.first_seen else "—",
                "last_seen": dev.last_seen.strftime("%Y-%m-%d %H:%M:%S") if dev.last_seen else "never",
                "online": is_online,
            }
        )
    total_samples = db.session.query(func.count(CellSample.id)).scalar() or 0
    return render_template(
        "admin.html",
        devices=rows,
        online_count=online,
        total_devices=len(rows),
        total_samples=total_samples,
        generated_at=datetime.utcnow().strftime("%Y-%m-%d %H:%M:%S UTC"),
    )


@app.get("/")
def root():
    return jsonify(service="network-cell-analyzer", admin="/admin")


def _init_db_once():
    """Create tables on startup. Idempotent — safe under gunicorn's multiple workers."""
    with app.app_context():
        try:
            db.create_all()
        except Exception as exc:  # noqa: BLE001
            # Don't crash workers if MySQL is briefly unavailable during deploy.
            print(f"[init_db] db.create_all() failed: {exc}")


# Run at import time so gunicorn workers create tables on first boot.
_init_db_once()


if __name__ == "__main__":
    # Local dev only. Railway/gunicorn ignore this block.
    # Port 5050 (port 5000 is hijacked by macOS AirPlay Receiver).
    app.run(host="0.0.0.0", port=int(os.environ.get("PORT", 5050)), debug=True)
