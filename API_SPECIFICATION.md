# HTTP API · v1

Development base URL is `http://127.0.0.1:8080/api/v1`. Production defaults to `/api/v1` on the UI origin. Set `VITE_API_BASE_URL` at build time to override the entire base including the version. Both routes are public, accept GET without a body or parameters and return JSON on success.

## GET /health

Returns 200 after a successful repository count on the categories table. An empty table is healthy. This checks database readiness. A server unable to start cannot answer the probe.

~~~json
{"status":"UP"}
~~~

## GET /categories

Returns 200 with an array in ascending display order. Each item has a stable lowercase slug and a human-readable name. An empty catalog yields `[]`. The first migration seeds these entries.

~~~json
[
  {"slug":"vegetables","name":"Vegetables"},
  {"slug":"fruits","name":"Fruits"},
  {"slug":"grains","name":"Grains"},
  {"slug":"pulses","name":"Pulses"}
]
~~~

## Failures

| Status | Meaning | Client handling |
| --- | --- | --- |
| 403 | CORS or security denied the request | Check the origin, HTTP method and route. The response body may be absent or plain text. |
| 503 | A database or transaction exception reached the controller advice | Allow a manual retry. |
| 500 | Unexpected application failure handled by the advice | Show general feedback. Inspect server logs locally. |

Example `application/problem+json` response while PostgreSQL is offline after startup

~~~json
{
  "detail": "Marketplace data is temporarily unavailable.",
  "instance": "/api/v1/health",
  "status": 503,
  "title": "Service Unavailable"
}
~~~

The UI checks response status before parsing JSON, validates types, cancels abandoned requests and uses a 10-second request timeout. Health and catalog states refresh independently. A blocked cross-origin response may appear as a network failure in a browser.

## Origin policy

Only configured exact HTTP(S) origins may read cross-origin responses. Dev defaults to `http://localhost:5173` and `http://127.0.0.1:5173`. PROD_ORIGINS defaults to empty. Separate entries with commas and omit trailing slashes. Allowed request headers are Accept and Content-Type. CORS handles preflight for GET. There are no authenticated or write endpoints in this version.

Run the PowerShell requests in [README](README.md#verify) or the explicit FoundationIT suite to check the contract.
