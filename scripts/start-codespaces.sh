#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
: "${CODESPACE_NAME:?Run this command inside GitHub Codespaces.}"
: "${GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN:?Codespaces port domain is required.}"
docker info >/dev/null
docker compose version
if [[ ! -f .env ]]; then python3 scripts/init-demo-env.py; fi
# Set the trusted browser origin without changing or printing the existing credentials.
export CORS_ORIGIN="https://${CODESPACE_NAME}-3000.${GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN}"
compose=(docker compose -f compose.yaml -f compose.demo.yaml)
"${compose[@]}" config --quiet
# Select the real application and its dependencies; observability can be added separately.
services=(postgres redis kafka gateway auth catalog inventory cart order payment notification frontend)
"${compose[@]}" --parallel 1 build "${services[@]}"
"${compose[@]}" up -d "${services[@]}"
"${compose[@]}" ps
echo "Storefront (initially private; open from the Codespaces Ports tab): ${CORS_ORIGIN}"
echo "Allow startup to finish, then run python3 scripts/smoke.py."
