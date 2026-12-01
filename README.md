# FuelStation360 backend

## Backend structure

Java packages are organized by feature under `com.fuelstation360`. Dealer onboarding, employees, equipment, role permissions, and opening balances use the same internal layout.

- `controller` handles HTTP routing, authenticated principals, and response status or headers.
- `service` holds validation, authorization decisions, and transaction boundaries.
- `dto/request` and `dto/response` define the API payloads.
- `mapper` declares the MyBatis queries. SQL lives in the corresponding classpath directory under `src/main/resources/com/fuelstation360`.

The authentication and status packages use these same boundaries. Spring Security configuration and session identity remain in `auth`. A small service can use a concrete class when it has no separate service interface.

Requires JDK 21. The Maven Wrapper supplies the project Maven version.

Run `.\mvnw.cmd spring-boot:run` on Windows for the local API at `http://127.0.0.1:8080`. Its `GET /api/v1/status` endpoint reports the API state and whether a database is connected. Responses use JSON. An unavailable configured database returns HTTP 503 with a Problem Details response.

For PostgreSQL, provide `FUEL360_DB_PASSWORD` securely in your local environment or IDE run configuration. The `postgres` profile is active by default. For an API-only run, explicitly set `SPRING_PROFILES_ACTIVE=standalone`. The profile defaults to the local `fuel_station360_db` database and `fuel_station360_app` role. Override those defaults with `FUEL360_DB_URL` and `FUEL360_DB_USER` when needed.

The PostgreSQL check runs a read-only query through MyBatis. With the `postgres` profile, Flyway applies pending versioned migrations at startup. V1 creates the business and access tables, V2 adds dealer onboarding, V3 adds user display names, and V4 adds password recovery tokens. Add a new migration for subsequent schema changes.

## Sign-in and business access

Use one cookie session for the following requests.

1. Get `/api/v1/auth/csrf`. Retain the session cookie and use the response's `headerName` and `token` on the next POST.
2. Post form fields `username` and `password` to `/api/v1/auth/login` as `application/x-www-form-urlencoded`. The Angular sign-in screen also sends `loginMode=admin` or `loginMode=other` to check the selected account type. Successful login returns 204. Invalid credentials or an incorrect account type return 401.
3. Get `/api/v1/auth/me` for the signed-in username and `/api/v1/businesses` for the authorized workspace list. Get `/api/v1/businesses/{id}` for a single business. Business lookup returns 404 for missing or out-of-scope records. Anonymous requests return 401.
4. Fetch a fresh CSRF token after login. Use it to post to `/api/v1/auth/logout`, which ends the session and returns 204.

In Postman, keep the cookie jar enabled and use the same hostname throughout. A login request sent as GET returns 401 for an anonymous caller. A POST with a missing or invalid CSRF token returns 403. Look up the response's `X-Request-ID` in the backend logs to find the status, duration, and any authentication or access denial details. Unhandled errors log the exception type. Set `LOGGING_LEVEL_COM_FUELSTATION360=DEBUG` to include successful API request summaries.

A signed-in user can post `currentPassword`, `newPassword`, and `confirmNewPassword` as JSON to `/api/v1/auth/password` with a CSRF token. Success returns 204 and ends the current session. The user can then sign in with the new password.

Password recovery uses the login ID and registered account email. Set `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, and `FUEL360_RESET_FROM` to enable email delivery. If the provider requires SMTP authentication and STARTTLS, set `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=true`, and `SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=true` in the backend environment. Set `FUEL360_PUBLIC_URL` to the trusted frontend origin for emailed links. It defaults to `http://127.0.0.1:4200` for local testing.

The reset link is single-use and expires in 30 minutes. Changing or resetting a password invalidates existing sessions on their next authorized request.

Sign-in uses active PostgreSQL accounts and Spring Security's prefixed password hashes, such as `{bcrypt}` followed by the BCrypt hash. Business access checks current membership and explicit central administrator grants.

## Dealer onboarding

Backend code is grouped by feature. The `auth` package owns sessions, password recovery, and workspace access. The `dealer` package owns dealer account creation and pump profiles. Both use the same password policy.

An application administrator can call `POST /api/v1/admin/dealers` with `username`, `dealerCode`, `dealerName`, registered recovery `email`, `temporaryPassword` and `confirmTemporaryPassword`. Both password fields must match exactly. This creates a dealer owner and a draft business in one transaction. The application administrator has no pump workspace through this role.

The dealer signs in to view and update their profile through `GET` and `PUT /api/v1/dealer/profile`. Configuration requires a pump display name, address, city or district, state, six-digit PIN, contact number and primary OMC name. Email is optional. Saving a draft makes it configured. Operational activation requires opening balance approval.

Owners can read and update the primary supplier through `GET` and `PUT /api/v1/businesses/{businessId}/primary-supplier`. Send `name` and optional `code`, `contactPerson`, `phone`, `email`, `gstin`, `address`, and `active` in the CSRF-protected PUT. Business Profile shares the primary supplier name and clears supplier details when the name changes there. Draft opening balances use the active primary supplier. Submitted and approved balances retain the name captured at submission.

Migration V15 adds supplier details and the other-suppliers table. Owners list and create other suppliers with `GET` and `POST /api/v1/businesses/{businessId}/suppliers` and edit them with `PUT /api/v1/businesses/{businessId}/suppliers/{id}`. Other suppliers require a name and category. Use the active flag to deactivate or reactivate a record.

## Employee management

The read-only employee roster is available in the PostgreSQL profile at `GET /api/v1/businesses/{businessId}/employees`. It lists business accounts, including the owner, with their display names, usernames, active role names and account statuses. An active owner can read their own pump's roster. Other authenticated callers receive 404 for that roster, and anonymous callers receive 401.

An active owner can load assignable roles at `GET /api/v1/businesses/{businessId}/employees/roles` and create a staff account with a CSRF-protected `POST /api/v1/businesses/{businessId}/employees`. Send `displayName`, `contactNumber`, `roleCode`, `username`, `temporaryPassword`, `confirmTemporaryPassword` and `active`. Flyway V5 seeds the Manager, Cashier, Attendant and Other roles. Creating an account records who assigned the role. Role labels are available immediately, and module-specific permissions are added with the corresponding modules.

Owners can edit a staff account through `GET` and `PUT /api/v1/businesses/{businessId}/employees/{employeeId}`. Send `displayName`, `contactNumber`, `roleCode` and `active` in the CSRF-protected PUT. The profile and role changes commit together. Changing account status invalidates existing sessions on their next protected request. Owner accounts and out-of-scope accounts are unavailable through this endpoint.

## Tank and nozzle configuration

Flyway V6 adds the Petrol, Diesel and Premium Petrol product catalog and pump-scoped equipment tables. An active pump owner can load configuration with `GET /api/v1/businesses/{businessId}/equipment`. Use CSRF-protected POST requests under `equipment/tanks`, `equipment/dispensers` and `equipment/nozzles` to create records. Use PUT on the corresponding `/{id}` URL to edit them.

| Equipment | Write body |
| --- | --- |
| Tank | `code`, `productId`, `capacityLitres`, `active` |
| Dispenser | `code` |
| Nozzle | `code`, `productId`, `tankId`, optional `dispenserId` |

Use the IDs returned by the configuration endpoint. Creation returns 201 and updates return 204. Duplicate equipment codes return 409. Invalid connections return 400 and out-of-scope equipment returns 404.

Codes are unique per pump and equipment type. Tank capacity is stored in litres. A nozzle has one current source tank of the same fuel type. V7 allows the dispenser to be left unassigned. Any selected dispenser must belong to the same pump. Multiple nozzles can share a tank. Inactivating a tank preserves existing mappings and prevents new assignments. PostgreSQL records each source change in `nozzle_tank_assignments`. Future sales and readings should store the assignment ID effective at capture time for historical reporting.

## Staff role permissions

Flyway V8 adds pump-scoped permission grants for Manager, Cashier, Attendant and Other. An active owner can read the role and permission catalog at `GET /api/v1/businesses/{businessId}/role-permissions`. To replace the configured permissions for a staff role, send a CSRF-protected PUT to the same path with `/{roleCode}` appended and body `{"permissionCodes":["VIEW_SALES"]}`. An empty list removes the role's configured permissions. Unknown codes return 400, and protected roles or pumps outside the owner's scope return 404.

No staff permissions are configured initially. This feature stores the owner's selections for upcoming Operations and Finance modules. Those modules will enforce the grants as their endpoints are implemented.

## Opening balance setup

Flyway V9 adds opening snapshots and the bank-account reference table. Owners and central administrators with an explicit grant for the pump can read or save a draft at `/api/v1/businesses/{businessId}/opening-balances`. Send the current revision with CSRF-protected PUT requests. Use PUT on `/submit` to submit a complete snapshot and PUT on `/approve` to approve it as the business owner. Approval activates the configured pump in the same transaction. Submitted figures and their references are frozen. Approved snapshots are immutable.

The wizard loads tanks, active bank accounts, and the primary OMC from business setup. Where no bank accounts are configured, the dealer must explicitly confirm a cash-only opening.

To correct a submission awaiting approval, the owner can PUT `/return` with the current revision and a reason. V10 records the original submission and returning owner in append-only history and reopens the same figures as a draft. Approved snapshots are ineligible.

## Bank accounts

Owners can list and create accounts at `/api/v1/businesses/{businessId}/bank-accounts`, read and edit them at `/{id}`, and PATCH `/{id}/activate` or `/{id}/deactivate`. Writes require CSRF protection. Send `bankName`, `accountHolderName`, `accountNumber`, `confirmAccountNumber`, `ifsc`, `accountType` (`CURRENT` or `SAVINGS`), and optional `branchName`. An edit can omit both number fields to keep an already protected number. Responses expose only the account ending.

From V13, PostgreSQL stores full account numbers as plain text and enforces uniqueness per business for those numbers. The API returns only the last four digits for display. Account saves require no encryption key. Existing records and approved opening balances keep their identifiers. Accounts saved under V12 with an encrypted number keep their old data until the owner re-enters the number on Edit. Duplicate checks include those accounts once their numbers have been re-entered.

`GET /api/v1/businesses/{businessId}/opening-balances/eligible-bank-accounts` lists active accounts for an authorized pump. The same references populate the opening balance draft automatically. The submitted snapshot captures the account names, holders, masked endings, and IFSC values; approval writes immutable `opening_bank_balance` rows. Later account edits or deactivation do not alter those records.
