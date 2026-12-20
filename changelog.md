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