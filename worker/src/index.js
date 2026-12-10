/**
 * A7 SPORTS proxy.
 *
 * The only job of this Worker is to hold the football-data.org key on the server so the app never carries one.
 * It answers GET requests for the handful of read-only endpoints the app uses and nothing else.
 * No request or response body is logged. The key is never echoed back.
 */

const ALLOWED = ["/v4/matches", "/v4/competitions", "/v4/teams", "/v4/persons", "/v4/areas"];
const UPSTREAM = "https://api.football-data.org";

function allowed(pathname) {
  return ALLOWED.some((p) => pathname === p || pathname.startsWith(p + "/"));
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    if (request.method !== "GET") return new Response("method not allowed", { status: 405 });
    if (!allowed(url.pathname)) return new Response("not found", { status: 404 });
    if (!env.FOOTBALL_DATA_KEY) return new Response("proxy not configured", { status: 503 });

    // A short shared cache keeps the app's polling off the provider's rate limit.
    const cache = caches.default;
    const cacheKey = new Request(url.toString(), { method: "GET" });
    const hit = await cache.match(cacheKey);
    if (hit) return hit;

    const upstream = await fetch(UPSTREAM + url.pathname + url.search, {
      headers: { "X-Auth-Token": env.FOOTBALL_DATA_KEY, Accept: "application/json" },
    });

    const body = await upstream.arrayBuffer();
    const response = new Response(body, {
      status: upstream.status,
      headers: {
        "content-type": upstream.headers.get("content-type") || "application/json",
        "cache-control": upstream.ok ? "public, max-age=60" : "no-store",
      },
    });
    if (upstream.ok) ctx.waitUntil(cache.put(cacheKey, response.clone()));
    return response;
  },
};
