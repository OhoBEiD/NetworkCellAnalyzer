"""Seed a default demo user (idempotent).

Usage:
    export DATABASE_URL='mysql+pymysql://root:YOUR_PASSWORD@127.0.0.1:3306/network_cell_analyzer'
    python seed.py
"""
from app import User, app, db

DEMO_USERNAME = "demo"
DEMO_PASSWORD = "demo"


def main():
    from werkzeug.security import generate_password_hash
    with app.app_context():
        existing = User.query.filter_by(username=DEMO_USERNAME).first()
        if existing:
            print(f"user '{DEMO_USERNAME}' already exists (id={existing.id}); nothing to do.")
            return
        user = User(
            username=DEMO_USERNAME,
            password_hash=generate_password_hash(DEMO_PASSWORD),
        )
        db.session.add(user)
        db.session.commit()
        print(f"created user '{DEMO_USERNAME}' / '{DEMO_PASSWORD}' (id={user.id})")


if __name__ == "__main__":
    main()
