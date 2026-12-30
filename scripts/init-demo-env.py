"""Create a fresh local or cloud-demo .env with unique credentials."""
import os
from pathlib import Path
from secrets import token_hex

project = Path(__file__).resolve().parents[1]
destination = project / ".env"
config = {
    "DB_PASSWORD": token_hex(24),
    "JWT_SECRET": token_hex(32),
    "INTERNAL_KEY": token_hex(32),
    "DEMO_ADMIN_PASSWORD": token_hex(20) + "Aa1!",
    "GRAFANA_PASSWORD": token_hex(24),
    "CACHE_ENABLED": "true",
    "CACHE_TTL": "120",
    "DB_POOL_SIZE": "5",
    "CORS_ORIGIN": "http://localhost:3000",
}
try:
    fd = os.open(destination, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
except FileExistsError:
    raise SystemExit("Existing .env preserved. Do not overwrite secrets for an existing database.")
with os.fdopen(fd, "w", encoding="utf-8") as output:
    output.write("\n".join(f"{k}={v}" for k, v in config.items()) + "\n")
print("Private .env created. Read the demo admin password locally; never commit .env.")
