# Launch the full ShopSphere stack in a browser with GitHub Codespaces

This is a remote development and interview demo option, not continuous production hosting. Nothing needs to be installed locally. GitHub must contain the extracted source files (not only a ZIP).

1. Create or use a personal repository and upload/push the project. Keep .env, credentials and runtime files out of Git.
2. Check https://github.com/settings/billing and ensure Codespaces cannot incur charges beyond the included quota. See https://docs.github.com/en/billing/concepts/product-billing/github-codespaces. The personal Free plan currently includes 120 core-hours and 15 GB-month of storage; on a 4-core machine that is up to 30 active hours per month if storage and any other usage permit. No payment method is required for included usage. If you have a payment method, set a strict zero add-on budget with usage blocked beyond it. Do not proceed if free usage is exhausted.
3. On the repository open Code > Codespaces > New codespace. Select the ShopSphere dev container and a machine that satisfies the stated 4-core/16 GB/32 GB minimum. This is an estimate for the complete development stack. The machine must be available to your account.
4. In the browser IDE's terminal run:

```bash
bash scripts/start-codespaces.sh
```

5. Wait for the services, then run `python3 scripts/smoke.py`. In the Ports tab open the forwarded port 3000 URL. Leave the port private at first; login and checkout must be tested against the HTTPS URL before sharing. The default forwarding policy is private. You can make only port 3000 public for a temporary interview demo if allowed by your account and after verifying the sandbox/security settings. Do not make gateway, databases or actuator ports public. Do not use real user/payment information. The admin password is generated in .env, not the default password.
6. Optional observability: run `docker compose -f compose.yaml -f compose.demo.yaml up -d prometheus grafana`; keep their ports private.
7. Stop the codespace when done to conserve core-hour quota. Stopped codespaces still use storage quota. Delete the codespace only after you have committed any desired code and backed up any demo data you want to retain. The public URL will not serve the app while the codespace is stopped.

## Verification

The devcontainer manifest and launch script have been syntax-checked, not deployed in a Codespace. The original backend, Kafka checkout and React browser workflows were tested on native services. A full Docker build is still unverified in the creation environment. The Codespaces environment is not intended as an always-on public demo and free allowances may change.

Official references:
- https://docs.github.com/en/codespaces/developing-in-a-codespace/forwarding-ports-in-your-codespace
- https://docs.github.com/en/codespaces/troubleshooting/troubleshooting-included-usage
