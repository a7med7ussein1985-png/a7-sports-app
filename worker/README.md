# A7 SPORTS proxy Worker

Holds the football-data.org key on the server so the public APK carries no credential.

- Answers only `GET` on `/v4/matches`, `/v4/competitions`, `/v4/teams`, `/v4/persons`, `/v4/areas` and their sub-paths.
- Caches successful answers for 60 seconds at the edge.
- Logs nothing: no request bodies, no response bodies, no key.
- The key lives in the Worker secret `FOOTBALL_DATA_KEY`, never in this repo.

## Deploy (once the token is in the vault)

```
export CLOUDFLARE_API_TOKEN="$(cat <vault file>)"      # never echoed
npx wrangler deploy --account-id 849cf7d081fe7160384cfb9001544b3b
npx wrangler secret put FOOTBALL_DATA_KEY --account-id 849cf7d081fe7160384cfb9001544b3b   # paste the key when asked
```

The app then points at `https://a7-sports-proxy.<account>.workers.dev` by setting `Config.workerBase` in
`A7Sports/app/src/main/java/com/a7/sports/Data.kt`. With that set, the app sends no key of its own.
