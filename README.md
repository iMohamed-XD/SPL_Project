 # Banking Client/Server Project Guide

This README is a class-by-class guide for the Java banking project. The project has two programs: a Swing client and a multithreaded server. The client displays screens and sends requests. The server validates requests, applies banking rules, and reads or updates the data files.

## Project layout

Keep Java package names aligned with their folders. With the base package `net.javapackage.java`, a suggested layout is:

```text
src/net/javapackage/java/
├── client/
│   ├── Client.java
│   ├── ClientConnection.java
│   └── ui/
│       ├── LoginPanel.java
│       ├── DashboardPanel.java
│       ├── TransferPanel.java
│       └── StatementPanel.java
├── common/
│   ├── Request.java
│   ├── Response.java
│   ├── Account.java
│   └── Transaction.java
└── server/
    ├── Server.java
    ├── ClientHandler.java
    ├── BankService.java
    ├── BankDatabase.java
    └── ui/
        └── AdminPanel.java

data/
├── accounts.txt
└── transactions.txt
```

The existing `Client.java` and `Server.java` can be moved into the matching packages as you reorganize. Update their `package` lines and imports when moving files. Keep `data/` outside `src/`; it contains runtime records, not Java source code.

## Client files

### `client/Client.java`

- Entry point for the client application (`main`).
- Creates the main Swing window and shared `ClientConnection`.
- Chooses which panel to display after connection or login.
- Does not contain banking rules, file access, or low-level socket code.

### `client/ClientConnection.java`

- Owns the client socket and the input/output streams.
- Connects to the host and port entered by the user (server default: port `9320`).
- Sends a `Request` and receives the matching `Response`.
- Provides connect, send, and disconnect methods to the UI.
- Runs blocking network reads away from Swing's Event Dispatch Thread; updates UI only through Swing-safe callbacks.
- Reports connection failures and server disconnects to the UI.

### `client/ui/LoginPanel.java`

- Displays account number and PIN fields plus a Login button.
- Checks that fields are not blank, then sends a login request through `ClientConnection`.
- Shows a useful error for a rejected login and asks `Client` to show the dashboard after success.
- Never stores the authoritative PIN or checks credentials itself.

### `client/ui/DashboardPanel.java`

- Shows the logged-in account's balance and available actions.
- Requests the current balance from the server when opened or refreshed.
- Navigates to withdrawal, transfer, and statement screens (or hosts those panels).
- Does not calculate or directly edit the balance.

### `client/ui/TransferPanel.java`

- Collects the destination account number and transfer amount.
- Performs basic input checks (positive numeric amount and non-empty destination).
- Sends the transfer request and displays the server's success or failure response.
- Does not decide whether the source has enough funds or update either balance.

### `client/ui/StatementPanel.java`

- Requests a short transaction statement for the logged-in account.
- Displays the transaction rows returned by the server, including date, type, amount, and related account where available.
- Does not read `transactions.txt` directly.

### `server/ui/AdminPanel.java`

- Provides the server-side admin screen to add, remove, and update accounts, as required by the project brief.
- Sends admin actions to `BankService` on the server process.
- Displays validation errors and operation results.
- Must not be exposed as an unauthenticated client operation. If admin users connect remotely, add an explicit admin login/authorization check.

## Shared data and message classes

### `common/Request.java`

- Represents one client command, such as `LOGIN`, `GET_BALANCE`, `WITHDRAW`, `TRANSFER`, or `GET_STATEMENT`.
- Carries only the fields needed for that command (for example account number, PIN, destination, amount).
- Validates the command shape where practical, but does not perform banking operations.
- Is the agreed message format between client and server. Keep its wire format consistent on both sides.

### `common/Response.java`

- Represents one server reply to a request.
- Includes success/failure status, a user-readable message, and any result data (such as balance or statement rows).
- Does not expose stack traces or sensitive PIN data to the client.

### `common/Account.java`

- Holds one account's full name, account number, balance, currency, opening date, and PIN as required by the brief.
- Provides constructors and getters; setters should be limited to fields the server is allowed to change.
- May provide simple value-level helpers, but authentication, file persistence, and transfer decisions belong elsewhere.
- Account number is the unique key used to find the account.

### `common/Transaction.java`

- Holds one transaction record: transaction number, source account, destination account, amount, and date (plus a transaction type if needed to distinguish withdrawal from transfer).
- Is used for recording and displaying transaction history.
- Does not itself change account balances.

## Server files

### `server/Server.java`

- Entry point for the server application and its Swing status/admin window.
- Opens a `ServerSocket` on port `9320` (or a configured port if the instructor permits that).
- Creates one shared `BankDatabase` and `BankService` for the server lifetime.
- Accepts incoming sockets and assigns each connection to a `ClientHandler` using an `ExecutorService`.
- Handles start/stop and shutdown of the listener and worker pool.
- Keeps Swing updates on the Event Dispatch Thread; does not implement login, transfers, or file parsing itself.

### `server/ClientHandler.java`

- Handles one connected client on one worker thread.
- Reads requests using the agreed protocol, calls the appropriate `BankService` method, and writes a response.
- Handles malformed requests, I/O errors, and client disconnects without crashing the server or other handlers.
- Closes that client's socket and streams when finished.
- Never creates a separate independent database per client; all handlers use the server's shared service/database.

### `server/BankService.java`

- Implements the banking use cases invoked by `ClientHandler` and `AdminPanel`.
- Authenticates account number plus PIN.
- Gets balances, validates and performs withdrawals, transfers between accounts, and builds short statements.
- Performs admin account add/update/remove operations.
- Checks business rules: account exists, amount is positive, sufficient funds, valid destination, and no transfer to the same account (if that is the chosen rule).
- Coordinates balance changes and transaction recording as one protected operation so concurrent client threads cannot spend the same funds or leave a half-finished transfer.
- Calls `BankDatabase` for storage; it does not parse text files itself.

### `server/BankDatabase.java`

- Loads `accounts.txt` and `transactions.txt` when the server starts.
- Converts each valid file row into an `Account` or `Transaction` and stores records in memory (for example, accounts keyed by account number).
- Exposes focused methods to find/list/add/update/remove accounts and list/record transactions; it does not decide whether a withdrawal is allowed.
- Saves changes back to the files when records change and reports file errors clearly.
- Uses one documented delimiter/escaping rule and date/number format. Rejects or reports malformed rows rather than silently corrupting data.
- Ensures concurrent reads/writes are safe. For transfers, let `BankService` coordinate both account updates and the transaction record under the same lock/transaction boundary.
- Use a stable path relative to the project or a configurable data directory, not a path tied to one developer's machine.

## Text file formats

Agree on the exact format before implementing the parser. A simple pipe-delimited format could be:

```text
# accounts.txt: fullName|accountNumber|balance|currency|openDate|pin
Mina Example|100001|1250.00|USD|2026-01-10|4821

# transactions.txt: transactionNumber|sourceAccount|destinationAccount|amount|date|type
1|100001|100002|25.00|2026-01-12|TRANSFER
```

Do not put `|` in names unless you implement escaping. Store money as `BigDecimal`, not `double`, to avoid rounding errors. Store dates in a consistent format such as ISO `yyyy-MM-dd`. Never log or display PINs.

## Request flow

For a balance check, the flow should be:

1. `DashboardPanel` asks `ClientConnection` to send a balance request.
2. `ClientConnection` sends it through the socket.
3. The client's `ClientHandler` reads it and calls `BankService`.
4. `BankService` checks the authenticated session/account and asks `BankDatabase` for the current balance.
5. `ClientHandler` returns a `Response`.
6. `ClientConnection` passes the result back to the panel, which updates the display on the Swing Event Dispatch Thread.

For withdrawal or transfer, `BankService` performs all validation and updates. The panel only collects input and displays the result.

## Build in this order

1. Define `Account`, `Transaction`, `Request`, and `Response`.
2. Implement `BankDatabase` loading and saving, then confirm the chosen file format.
3. Start the server on port `9320` and handle multiple connections.
4. Define and test one simple request/response format.
5. Implement login, then balance enquiry.
6. Add withdrawal, transfer, and statement one at a time.
7. Add admin account management and protect those operations.
8. Add validation and safe concurrent updates around every balance-changing operation.

## Clarify with the instructor

The project brief says “charge the balance of another account.” Confirm whether this means transferring money to another account, and confirm the expected rules and transaction file fields before finalizing `TRANSFER` behavior.
