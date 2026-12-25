## 1.8.2

Report the deployed version from `/api/version` instead of a hardcoded `1.0.0`.

## 1.8.1

Type-check the XRP and Cardano payment providers at compile time, so an xrpl4j or cardano-client-lib upgrade that
removes or renames a method fails the build instead of failing at runtime. No runtime change.

## 1.8.0

Upgrade xrpl4j to 7.0.0. XRP payouts are built, signed and submitted the same way; a testnet payout on 7.0.0 was
validated with `tesSUCCESS`. The XRP integration test now expects the normalized `SUBMITTED` status.

## 1.7.0

Use micronaut-utility-beans 3.0.3 (micronaut-security-utils 4.1.0): a request whose token arrives while a cold instance
is still loading the published key set waits for it instead of being rejected with 401. Start from a JDK AOT cache
trained at deploy time and compile with C1 only, so a cold instance is ready in about half the time without a burst of
compilation memory.

## 1.6.0

Fetch one app token per instance with micronaut-utility-beans 3.0.2 (secure-http-utils 3.4.0): concurrent callers share
it and it is refreshed a minute before it expires, instead of one token per concurrent request. Each instance accepts up
to 20 concurrent requests, up from App Engine's default of 10, so a normal page load stays on one instance instead of
starting new ones.

## 1.5.0

Upgrade to Micronaut platform 5.2.11 and Gradle 9.9.4, and run controllers on virtual threads
(`thread-selection: AUTO`), so a slow downstream call no longer holds up other requests on the instance. Libraries
aligned with the platform: micronaut-utility-beans 3.0.1 and micronaut-ui-auth 2.0.1. Frontend: axios 1.23.0, cypress
16.7.0, eslint-plugin-vue 10.14.0 and vite 8.4.5.

## 1.4.0

Trust only auth's published key set for access and session tokens (micronaut-utility-beans 3.0.0 and micronaut-ui-auth
2.0.0): tokens signed with the former shared HS512 key are refused, and the key set loads at startup and refreshes in
the background, so requests never fetch keys themselves.

## 1.3.0

Verify access and session tokens with the shared `TokenVerifier` (micronaut-utility-beans 2.3.0 and micronaut-ui-auth
1.3.0): RS256 tokens signed by a key in auth's published key set are accepted alongside legacy HS512 tokens, which
still need `signingKey`.

The version lives only in `appVersion`, driven by gradle-trevorism-versioning-plugin, so a deploy creates a new App
Engine version instead of overwriting `1-0-0`, and the OpenAPI document reports the real version.

## 1.2.0

Remove the unused management module, so billing no longer serves the built-in
management endpoints. Liveness checks should use /api/ping.

## 1.1.0

Move the session onto the shared auth libraries. The payment form follows a login
or a logout without waiting for the tab to regain focus.

## 1.0.0

Adding XRP and Cardano test/prod network payments.

## 0.1.0

Upgrade to Micronaut 5.0.0, Java 25, Gradle 9.x, and latest dependencies.

## 0.0.1

Initial release of the billing API.