"""Operator CLI for partner onboarding.

  python -m app.cli create-client --name "Platform A" --org "Partner Ltd"
  python -m app.cli issue-key --client-id <id>
  python -m app.cli revoke-key --key-prefix kwa_live_abc123
  python -m app.cli suspend-client --client-id <id>

API keys are printed once. Only a SHA-256 hash is stored.
"""

from __future__ import annotations

import argparse
import sys

from sqlalchemy import select

from app.config import get_settings
from app.db import ApiClient, ApiKey, Base, make_engine, make_session_factory
from app.security import generate_api_key


def main(argv: list[str] | None = None) -> int:
    settings = get_settings()
    engine = make_engine(settings.database_url)
    Base.metadata.create_all(engine)
    Session = make_session_factory(engine)

    parser = argparse.ArgumentParser(prog="kawaai-admin")
    sub = parser.add_subparsers(dest="cmd", required=True)

    c = sub.add_parser("create-client", help="Register a partner and issue its first key")
    c.add_argument("--name", required=True)
    c.add_argument("--org", required=True)

    i = sub.add_parser("issue-key", help="Issue an additional key for a client")
    i.add_argument("--client-id", required=True)

    r = sub.add_parser("revoke-key", help="Revoke a key by its prefix")
    r.add_argument("--key-prefix", required=True)

    s = sub.add_parser("suspend-client", help="Block all keys of a client")
    s.add_argument("--client-id", required=True)

    args = parser.parse_args(argv)

    with Session() as session:
        if args.cmd == "create-client":
            client = ApiClient(name=args.name, organisation=args.org)
            session.add(client)
            session.flush()
            plaintext, prefix, digest = generate_api_key()
            session.add(ApiKey(client_id=client.id, key_prefix=prefix, key_hash=digest))
            session.commit()
            print(f"client_id: {client.id}")
            print(f"api_key:   {plaintext}   (shown once; store it securely)")
        elif args.cmd == "issue-key":
            if session.get(ApiClient, args.client_id) is None:
                print("unknown client", file=sys.stderr)
                return 1
            plaintext, prefix, digest = generate_api_key()
            session.add(ApiKey(client_id=args.client_id, key_prefix=prefix, key_hash=digest))
            session.commit()
            print(f"api_key: {plaintext}   (shown once)")
        elif args.cmd == "revoke-key":
            from datetime import datetime, timezone

            keys = session.scalars(select(ApiKey).where(ApiKey.key_prefix == args.key_prefix)).all()
            if not keys:
                print("no key with that prefix", file=sys.stderr)
                return 1
            for k in keys:
                k.revoked_at = datetime.now(timezone.utc)
            session.commit()
            print(f"revoked {len(keys)} key(s)")
        elif args.cmd == "suspend-client":
            client = session.get(ApiClient, args.client_id)
            if client is None:
                print("unknown client", file=sys.stderr)
                return 1
            client.status = "suspended"
            session.commit()
            print("client suspended")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
