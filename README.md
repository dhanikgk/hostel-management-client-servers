# Hostel Management System (Java, TCP Socket Programming)

A complete **client-server** application for running a college hostel. A **server** keeps all the data
and many **clients** (a Swing desktop app) connect to it over **TCP sockets**, log in, and manage students,
rooms, fees, complaints, visitors and notices.

> **Author:** DHANIK GK K- BNMIT, Dept. of CSE
> **Course:** Computer Networks - Socket Programming Project
> **Language:** Java (no external libraries - only the standard JDK)

---

## Table of contents

1. [What does it do?](#1-what-does-it-do)
2. [Screenshots](#2-screenshots)
3. [Quick start (5 minutes)](#3-quick-start-5-minutes)
4. [Project structure](#4-project-structure)
5. [Socket programming explained (read this first!)](#5-socket-programming-explained)
6. [The protocol - every command](#6-the-protocol---every-command)
7. [How the code works](#7-how-the-code-works)
8. [Data storage](#8-data-storage)
9. [Business rules and validation](#9-business-rules-and-validation)
10. [Testing](#10-testing)
11. [Troubleshooting](#11-troubleshooting)
12. [Viva questions and answers](#12-viva-questions-and-answers)
13. [Ideas to extend the project](#13-ideas-to-extend-the-project)
14. [Glossary](#14-glossary)

---

## 1. What does it do?

In a real hostel the **warden** keeps registers: who lives in which room, who has paid the fee, which
complaints are open, who visited whom. This program replaces the registers with one shared system.

There are two kinds of users, and the **server** decides what each one may do:

| Area | Warden (admin) | Student |
|---|---|---|
| Login / change password | yes | yes |
| Dashboard (beds, fees, complaints ...) | yes | - |
| Students: add, update, search, remove | yes | - |
| Rooms: add, update, delete, occupancy | yes | - |
| Allot a room / vacate a room (capacity checked) | yes | - |
| Fees: record payment, balance, pending-dues list | yes | see **own** status and payments |
| Complaints | see all, change status, add remark | raise a complaint, see **own** with status |
| Visitors: log entry and exit | yes | - |
| Notice board | post and delete | read |
| My profile (details + room) | - | yes |

Default accounts:

| Role | Username | Password |
|---|---|---|
| Warden | `admin` | `admin123` |
| Student | the student's USN, e.g. `1BG24CS044` | `welcome123` (change it in the **Account** tab) |

A student account is created automatically when the warden adds the student.

---

## 2. Screenshots

All pictures are produced by `UiDemo` (see [Testing](#10-testing)): it drives the real screens
(types into the fields, clicks the buttons) against a real server and saves each screen as an image.
On your computer the window has the normal title bar around the same content.

| Screen | Picture |
|---|---|
| Login | ![login](docs/screenshots/01_login.png) |
| Login error (wrong password) | ![login error](docs/screenshots/02_login_error.png) |
| Warden - Dashboard | ![dashboard](docs/screenshots/03_dashboard.png) |
| Warden - Students | ![students](docs/screenshots/04_students.png) |
| Warden - Rooms | ![rooms](docs/screenshots/05_rooms.png) |
| Warden - Allotment | ![allotment](docs/screenshots/06_allotment.png) |
| Warden - Fees | ![fees](docs/screenshots/07_fees.png) |
| Warden - Complaints | ![complaints](docs/screenshots/08_complaints_admin.png) |
| Warden - Visitors | ![visitors](docs/screenshots/09_visitors.png) |
| Warden - Notices | ![notices](docs/screenshots/10_notices.png) |
| Student - Profile | ![profile](docs/screenshots/11_student_profile.png) |
| Student - Fees | ![student fees](docs/screenshots/12_student_fees.png) |
| Student - Complaints | ![student complaints](docs/screenshots/13_student_complaints.png) |
| Student - Notices | ![student notices](docs/screenshots/14_student_notices.png) |
| Account (change password) | ![account](docs/screenshots/15_account.png) |

---

## 3. Quick start (5 minutes)

### Easiest way (Windows)
1. **Extract the zip first** (right-click, Extract All). Do not run files from inside the zip.
2. Double-click **`run-all.bat`**. It compiles (first time only), opens the server in its own window and then opens the login window. Log in as `admin` / `admin123`.
3. If a window closes by itself, open **Command Prompt in the project folder** instead (type `cmd` in the folder's address bar and press Enter) and run `run-all.bat` there. The window then stays open and shows the error. The scripts also stop at a `pause` so you can read any message.

### Easiest way (VS Code)
1. Install the **Extension Pack for Java** (search "Extension Pack for Java" in the Extensions tab).
2. **File > Open Folder** and open the `HostelManagement` folder (the one that contains `src`).
3. Open **Run and Debug** (Ctrl+Shift+D), choose **Server + App** from the drop-down and press the green button. The server output appears in the Debug Console and the login window opens.
4. Or open `src/HostelServer.java` and press **Run** above `main`, then do the same for `src/HostelApp.java`.

**You need:** JDK 8 or newer (`java -version` and `javac -version` must both work).

### Step 1 - compile
```
Windows :  compile.bat
Linux/Mac: ./compile.sh
```
(or by hand: `mkdir out` then `javac -d out src/*.java`)

### Step 2 - start the server (leave this window open)
```
Windows :  run-server.bat
Linux/Mac: ./run-server.sh
```
You should see:
```
[08:47:02] HOSTEL SERVER waiting for the CLIENTS on TCP port 6000 ...
```

### Step 3 - start the app (open a **new** window)
```
Windows :  run-app.bat
Linux/Mac: ./run-app.sh
```
Log in as `admin` / `admin123` (host `localhost`, port `6000`).

### Step 4 - try a typical day
1. **Rooms** tab: add `A101` (Double, capacity 2, fee 4500, floor 1).
2. **Students** tab: add a student (USN, name, 10-digit phone, course, year 1-4, guardian, guardian phone).
3. **Allotment** tab: pick the student and the room, press *Allot room*.
4. **Fees** tab: pick the student, enter an amount, press *Record payment*; *Check balance* shows the status.
5. Click **Logout**, then log in as the student (USN / `welcome123`): see the profile, fees, raise a **Complaint**.
6. Log in as the warden again: **Complaints** tab, select the complaint, set *IN_PROGRESS* and a remark.

### Using several computers
Start the server on one computer, find its IP address (`ipconfig` / `ip a`), and on the other computers
type that IP in the **Server host** box of the login screen. Both computers must be on the same network
and the server's firewall must allow TCP port 6000.

### Other programs
| Command | What it is |
|---|---|
| `run-console.bat` / `./run-console.sh` | Raw protocol client: type `LOGIN|admin|admin123` yourself and see the answers. Best way to *see* sockets working. |
| `run-tests.bat` / `./run-tests.sh` | Runs the automatic tests (93 socket checks + 24 UI checks). |

---

## 4. Project structure

```
HostelManagement/
|-- src/
|   |-- Protocol.java        shared message format (split / join / escape)
|   |-- HostelException.java business-rule error that is sent back to the client
|   |-- Table.java           tiny file-backed table (one text file per table)
|   |-- HostelData.java      ALL hostel rules + storage (thread-safe)
|   |-- HostelServer.java    TCP SERVER: sockets, one thread per client, command dispatcher
|   |-- HostelClient.java    TCP CLIENT library: connect, send request, read response
|   |-- ConsoleClient.java   raw protocol shell (for learning / debugging)
|   |-- HostelApp.java       Swing UI: login screen + warden tabs + student tabs
|   |-- HostelTest.java      socket-level test (93 checks)
|   `-- UiDemo.java          clicks through the real UI and saves screenshots (24 checks)
|-- docs/
|   |-- screenshots/         pictures used in this README
|   `-- sample-session.txt   a real client + server transcript
|-- compile / run-server / run-app / run-console / run-tests   (.bat for Windows, .sh for Linux/Mac)
`-- data/                    created by the server on first start (the database)
```

How the pieces talk to each other:

```
 +-------------------+          TCP connection (port 6000)           +-------------------------+
 |  HostelApp (GUI)  |  --- "STUDENT_ADD|1BG24CS044|Asha|..." --->   |  HostelServer           |
 |  HostelClient     |  <-- "OK|0|Student added ..."  -------------   |   - ClientHandler (C1)  |
 +-------------------+                                               |   - ClientHandler (C2)  |
 +-------------------+          (another client, same time)          |   - ClientHandler (C3)  |
 |  HostelApp (GUI)  |  <---------------------------------------->   |          |              |
 +-------------------+                                               |      HostelData         |
                                                                     |          |              |
                                                                     |      data/*.txt files   |
                                                                     +-------------------------+
```
The GUI never touches the files. **Only the server reads and writes data**; clients only send commands.

---

## 5. Socket programming explained

This chapter explains everything from zero. Every code snippet is taken from this project, so you can
open the file and see it in context.

### 5.1 The basics: IP address, port, protocol

* **IP address** - the address of a computer on a network, e.g. `192.168.1.10`. `localhost` /
  `127.0.0.1` always means "this same computer" (handy for testing).
* **Port** - a number from 0 to 65535 that selects *which program* on that computer should receive the
  data. One computer can run many network programs at once; each listens on its own port.
  Our server uses **6000**. (Ports below 1024 need administrator rights.)
* **Protocol** - the agreed rules for the conversation. **TCP** decides how bytes travel; our own
  **application protocol** (section 6) decides what the messages mean.

Think of a hostel building: the IP address is the building's address, the port is the room number, and
the protocol is the language the two people speak.

### 5.2 What is a socket?

A **socket** is one end of a two-way communication line between two programs. Your program writes bytes
into its socket and the operating system delivers them to the socket on the other computer, and vice versa.
In Java, a socket looks like any other stream: you **read** from it and **write** to it.

Java has two main classes:

| Class | Used by | Meaning |
|---|---|---|
| `ServerSocket` | the server | waits at a port for clients to arrive |
| `Socket` | client **and** server | one connected line between a client and the server |

### 5.3 TCP or UDP? Why TCP here

| | TCP (`Socket`) | UDP (`DatagramSocket`) |
|---|---|---|
| Connection | yes, set up first (3-way handshake) | none |
| Delivery | guaranteed, in order, no duplicates | may be lost, reordered |
| Style | continuous **stream of bytes** | separate packets |
| Speed | slower (does more work) | faster |
| Good for | login, money, records, files | video calls, games, live data |

A hostel system must never lose or reorder a fee payment, so it uses **TCP**.

### 5.4 The client-server model

* The **server** starts first, claims a port, and **waits**. It never starts a conversation.
* A **client** starts later, knows the server's IP and port, and **connects**.
* After the connection exists, both sides can send and receive. In this project the client always asks
  (request) and the server always answers (response).

One server serves many clients - that is why the data lives on the server, not in the GUI.

### 5.5 Server steps: socket - bind - listen - accept - read/write - close

This is the same sequence as the lab sample, which is written in C with `socket()`, `bind()`, `listen()`
and `accept()`. Java wraps them in `ServerSocket`:

| Step | C function | Java (HostelServer.java) | What it does |
|---|---|---|---|
| 1 | `socket()` | `new ServerSocket()` | creates the socket |
| 2 | `bind()` | `serverSocket.bind(new InetSocketAddress(port), 50)` | attaches it to port 6000 |
| 3 | `listen()` | done by `bind()` (the `50` is the *backlog*) | starts waiting; up to 50 clients may queue |
| 4 | `accept()` | `serverSocket.accept()` | blocks until a client arrives, returns a new `Socket` for that client |
| 5 | `read()` / `write()` | `in.readLine()` / `out.write(...)` | exchange messages |
| 6 | `close()` | `socket.close()` (try-with-resources) | ends the conversation |

The real code:

```java
// Step 1: create the TCP socket
serverSocket = new ServerSocket();
serverSocket.setReuseAddress(true);               // allows a quick restart on the same port

// Step 2 + 3: bind to the port and start listening (queue of 50 waiting clients)
serverSocket.bind(new InetSocketAddress(requestedPort), 50);

// Step 4: accept() in a loop. For every client start a new thread.
while (running) {
    Socket client = serverSocket.accept();        // waits here until somebody connects
    Thread t = new Thread(new ClientHandler(client, no));
    t.setDaemon(true);
    t.start();
}
```

Important idea: `ServerSocket` is only the **door**. `accept()` returns a *different* `Socket` that is the
private line to that one client. The door goes back to waiting for the next visitor.

### 5.6 Client steps: socket - connect - write/read - close

```java
socket = new Socket();                                         // Step 1: create
socket.connect(new InetSocketAddress(host, port), 4000);       // Step 2: connect (give up after 4 s)
socket.setSoTimeout(15000);                                    // wait at most 15 s for a reply
in  = new BufferedReader(new InputStreamReader(socket.getInputStream(),  StandardCharsets.UTF_8));
out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
```
```java
out.write(line); out.write('\n'); out.flush();                 // Step 3: send one request line
String header = in.readLine();                                 // Step 4: read the response header
```
In C the client calls `socket()` and `connect()`. In Java `connect()` does the TCP handshake.

### 5.7 Streams: how bytes become text

A `Socket` gives two raw byte streams: `getInputStream()` (bytes arriving) and `getOutputStream()`
(bytes leaving). We wrap them to work with text lines:

* `InputStreamReader(..., UTF_8)` turns bytes into characters (UTF-8 so every language works).
* `BufferedReader.readLine()` reads characters until the end of a line. **It blocks** (waits) until a
  full line has arrived.
* `BufferedWriter` collects text; **`flush()` is essential** - without it the text can stay in the
  program's buffer and never be sent, and the other side waits forever.

### 5.7a Why we need "message framing"

TCP is a **stream of bytes**, not a stream of messages. If the client sends two requests quickly,
the server may read them together or in pieces. TCP guarantees the *bytes arrive in order*, but not
where one message ends. So the application must mark the end of each message.

Our rule is the simplest one: **one message = one line, ending with `\n`**.

* Requests:  `COMMAND|arg1|arg2|...`
* Responses: first line `OK|<number of rows>|<message>` or `ERR|<message>`, then that many lines, one
  record per line, fields separated by `|`.

What if a notice contains a `|` or a new line? Then the structure would break, so `Protocol.esc()` escapes it:

| Character in the data | Sent as |
|---|---|
| `\` | `\\` |
| `|` | `\p` |
| new line | `\n` |

`HostelTest` proves this: a notice `Water cut | 10 am to 2 pm` + new line arrives unchanged.

Example conversation (a real one, see `docs/sample-session.txt`):

```
client -> LOGIN|admin|admin123
server -> OK|1|Welcome Warden
server -> ADMIN|Warden|
client -> ROOM_ADD|A101|2|Double|4500|1
server -> OK|0|Room added
client -> ALLOT|1BG24CS044|A101
server -> OK|0|Room A101 allotted to 1BG24CS044
client -> FLY_TO_MOON
server -> ERR|Unknown command FLY_TO_MOON
```

### 5.8 Blocking, and why every client needs its own thread

`accept()` and `readLine()` **block**: the program stops at that line until something happens. If the
server handled clients one after another in a single thread, client B would have to wait until client A
disconnected. So:

```
main thread        : accept() -> new thread for client 1 -> accept() -> new thread for client 2 -> ...
thread "client-C1" : readLine() -> handle command -> write answer -> readLine() ... (until C1 leaves)
thread "client-C2" : readLine() -> handle command -> write answer -> readLine() ... (until C2 leaves)
```
That is the **thread-per-client** model (`ClientHandler implements Runnable`). It is easy to understand and
fine for a hostel (tens of users). Big systems use thread pools or non-blocking I/O (`java.nio`).

### 5.9 Session state: who is this connection?

A TCP connection stays open for the whole conversation, so the server can **remember** things per
connection. After a successful `LOGIN`, `ClientHandler` stores the user, role and USN in its own fields:

```java
private String user, role = "", name = "", usn = "";   // the "session", one per connection
...
if (role.isEmpty()) throw new HostelException("Please LOGIN first");
```

Because the student's USN comes from the **session** and not from the request, a student cannot pretend
to be another student by sending someone else's USN. **Permissions are always checked on the server**
(`needAdmin()`, `needStudent()`), never trusted to the GUI - a modified client could send any command.

### 5.10 Concurrency: many threads, one set of data

All client threads use one `HostelData` object. If two threads changed the same list at the same moment,
data could be lost or damaged (a *race condition*). For example: two wardens add a notice at the same
time and both get id 7. The fix is `synchronized`: every public method of `HostelData` is synchronized,
so only one thread runs inside at a time.

`HostelTest` proves it: **8 clients x 25 notices at the same time -> 200 notices stored with 200 different ids,
no errors.**

### 5.11 Timeouts and errors

A network can fail in many ways, so every wait has a limit:

| Setting | Where | Meaning |
|---|---|---|
| `socket.connect(addr, 4000)` | client | give up connecting after 4 seconds |
| `socket.setSoTimeout(15000)` | client | give up waiting for a reply after 15 seconds |
| `socket.setSoTimeout(5*60*1000)` | server | close a client that has been silent for 5 minutes |

Common exceptions:

| Exception | Meaning | Typical cause / fix |
|---|---|---|
| `ConnectException: Connection refused` | nobody is listening on that port | server not started, or wrong port |
| `BindException: Address already in use` | port is taken | another server is running; use another port |
| `SocketTimeoutException` | waited too long | server busy/hung, or network problem |
| `UnknownHostException` | host name cannot be found | typing mistake in the host name |
| `SocketException: Connection reset` | the other side closed suddenly | the program on the other side crashed or was closed |
| `EOFException` / `readLine()` returns `null` | the other side closed the connection normally | not an error: end of conversation |

### 5.12 Closing resources

Sockets use operating-system resources, so they must always be closed. The server uses
**try-with-resources**, which closes the socket even if an exception happens:

```java
try (Socket s = socket;
     BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), UTF_8))) {
    ...
} finally {
    log(tag + " disconnected");
}
```
The client sends `QUIT` and then closes its socket in `HostelClient.close()`.

### 5.13 Try it yourself: see the protocol with your own eyes

1. Start the server (`run-server`).
2. Start the raw client (`run-console`) and type:
```
> PING
OK  PONG
> DASHBOARD
ERR Please LOGIN first
> LOGIN|admin|admin123
OK  Welcome Warden
> DASHBOARD
OK
    Students | 0
    Rooms | 0
    ...
> QUIT
```
3. Watch the **server window**: every line you type appears there as a log entry (passwords are
   replaced by `****`).

You can also talk to the server with any telnet-like tool, because the protocol is plain text:
`nc localhost 6000` (Linux/Mac), or the `telnet` client on Windows.

### 5.14 Security notes (and what is NOT secure)

* Passwords are never stored as plain text: each password is stored as `SHA-256(salt + password)` with a
  random 8-byte salt per user (`HostelData.hash`).
* The server never prints passwords in its log.
* All permission checks are on the server.
* All input is validated on the server (`HostelData`), even though the GUI also limits input.
* **The connection itself is not encrypted.** Anybody on the same network could read the traffic. For a
  real deployment use TLS: `SSLServerSocket` / `SSLSocket` instead of `ServerSocket` / `Socket` - the rest
  of the code stays the same.
* The data files are plain text (readable by anyone who can open the `data` folder).

---

## 6. The protocol - every command

Format reminder - request: `COMMAND|arg1|arg2...`; response: `OK|<rows>|<message>` + rows, or `ERR|<message>`.
"Who": **A** = warden only, **S** = student only, **All** = any logged-in user.

### General

| Command | Arguments | Who | Answer |
|---|---|---|---|
| `PING` | - | anyone, even before login | `OK|0|PONG` |
| `LOGIN` | `user|password` | anyone | 1 row: `role, name, usn` |
| `LOGOUT` | - | All | message |
| `CHANGE_PASSWORD` | `oldPassword|newPassword` | All | message (new password needs 6+ characters) |
| `QUIT` | - | anyone | `OK|0|Goodbye`, then the server closes the connection |

### Warden commands

| Command | Arguments | Rows returned |
|---|---|---|
| `DASHBOARD` | - | `label, value` (students, rooms, beds, occupied, free, open complaints, fees collected, fees pending, visitors inside, notices) |
| `STUDENT_ADD` | `usn|name|phone|course|year|guardian|guardianPhone` | - (also creates the login) |
| `STUDENT_UPDATE` | same 7 arguments | - |
| `STUDENT_DELETE` | `usn` | - (refused if dues are pending) |
| `STUDENT_LIST` | `[filter]` | `usn, name, phone, course, year, guardian, guardianPhone, room` |
| `ROOM_ADD` | `roomNo|capacity|type|fee|floor` | - |
| `ROOM_UPDATE` | same 5 arguments | - |
| `ROOM_DELETE` | `roomNo` | - (refused if occupied) |
| `ROOM_LIST` | - | `roomNo, type, capacity, occupied, fee, floor` |
| `ALLOT` | `usn|roomNo` | - |
| `VACATE` | `usn` | - (refused if dues are pending) |
| `ALLOT_LIST` | - | `usn, name, room, allotDate` |
| `FEE_PAY` | `usn|month(YYYY-MM)|amount|mode` | - (message contains the receipt number) |
| `FEE_DUES` | - | `usn, name, room, monthlyFee, monthsBilled, paid, balance` |
| `COMPLAINT_UPDATE` | `id|status|remark` | - |
| `VISITOR_ADD` | `usn|visitorName|relation|purpose` | - |
| `VISITOR_OUT` | `id` | - |
| `VISITOR_LIST` | - | `id, usn, student, visitor, relation, purpose, timeIn, timeOut` |
| `NOTICE_ADD` | `title|body` | - |
| `NOTICE_DELETE` | `id` | - |

### Commands whose answer depends on who is logged in

| Command | Arguments | Warden gets | Student gets |
|---|---|---|---|
| `FEE_LIST` | `[usn]` | all payments (optionally one student) | only own payments |
| `FEE_STATUS` | `usn` | status of that student | own status (argument ignored) |
| `COMPLAINT_LIST` | - | all complaints | only own complaints |
| `NOTICE_LIST` | - | all notices | all notices |

Rows: `FEE_LIST` = `id, usn, student, month, amount, date, mode`; `FEE_STATUS` = `key, value` rows;
`COMPLAINT_LIST` = `id, usn, student, category, description, status, date, remark`;
`NOTICE_LIST` = `id, title, body, date, postedBy`.

### Student-only commands

| Command | Arguments | Answer |
|---|---|---|
| `MYPROFILE` | - | `key, value` rows (details and room) |
| `COMPLAINT_ADD` | `category|description` | message with the complaint id |

### Allowed values

* Room types: `Single, Double, Triple, Dormitory`
* Payment modes: `Cash, UPI, Card, Cheque`
* Complaint categories: `Electrical, Plumbing, Cleaning, Internet, Mess/Food, Furniture, Other`
* Complaint status: `OPEN, IN_PROGRESS, RESOLVED`

---

## 7. How the code works

### 7.1 One request, step by step

What happens when the warden presses **Add** on the Students tab:

1. `HostelApp.StudentsTab.add()` collects the 7 text fields and calls `call("STUDENT_ADD", values)`.
2. `MainPanel.call()` -> `HostelClient.request()` builds the line with `Protocol.join(...)`, writes it to the
   socket and **flushes**.
3. On the server, the thread `client-C1` is blocked in `in.readLine()`. The line arrives, `Protocol.split()`
   gives the fields, `dispatch("STUDENT_ADD", fields)` runs.
4. `dispatch` checks `needAdmin()`, then calls `data.addStudent(...)`.
5. `HostelData.addStudent` (synchronized) validates every field, writes `students.txt` and creates the login in
   `users.txt`. A broken rule throws `HostelException("Phone must be 10 digits")`.
6. The server writes `OK|0|Student added. Login: ...` (or `ERR|...`) and flushes.
7. `HostelClient.request()` reads the response; the status bar turns green (or red); the table refreshes.

### 7.2 The classes

| Class | Responsibility |
|---|---|
| `Protocol` | The only place that knows the message format: `join`, `split`, `esc`, `unesc`. |
| `HostelException` | A normal "business" error (bad input, duplicate, not found). Its text goes to the user. |
| `Table` | Generic table: rows are `String[]`, one line per row in a text file, auto-increment id, atomic save (write temp file, then rename). |
| `HostelData` | The brain: validation, login/passwords, students, rooms, allotment, fees, complaints, visitors, notices, dashboard. No networking code at all - so it can be tested alone. |
| `HostelServer` | Networking only: `ServerSocket`, accept loop, `ClientHandler` thread, session, permission checks, command dispatch, logging. |
| `HostelClient` | Networking only on the client side: connect, `request(...)`, parse the response. Used by the GUI, the console client and the tests. |
| `HostelApp` | Swing screens. Never touches files; every action is a request to the server. |
| `ConsoleClient` | Typing protocol lines by hand. |
| `HostelTest` / `UiDemo` | Automatic tests. |

Keeping **networking** (`HostelServer`, `HostelClient`) separate from **rules** (`HostelData`) and from
**screens** (`HostelApp`) makes each part small and easy to explain.

### 7.3 How the fee balance is calculated

* Monthly fee = the fee of the student's room.
* Months billed = calendar months from the allotment month up to the current month, **both included**
  (allotted on 2026-12-04 -> December is already billed: 1 month).
* Balance = monthly fee x months billed - total of all payments.
* `FEE_DUES` lists students whose balance is above zero. A negative balance means advance payment.

---

## 8. Data storage

No database software is needed. The server keeps seven small text files in the `data/` folder (created
automatically the first time the server runs):

| File | Columns |
|---|---|
| `users.txt` | username, salt, passwordHash, role, usn |
| `students.txt` | usn, name, phone, course, year, guardian, guardianPhone, room, allotDate |
| `rooms.txt` | roomNo, capacity, type, fee, floor |
| `payments.txt` | id, usn, month, amount, date, mode |
| `complaints.txt` | id, usn, category, description, status, date, remark |
| `visitors.txt` | id, usn, visitor, relation, purpose, timeIn, timeOut |
| `notices.txt` | id, title, body, date, postedBy |

* One line = one record, fields separated by `|` (same escaping as the network protocol).
* Every change is saved immediately. A save writes a temporary file first and then renames it, so a crash
  cannot leave a half-written file.
* **Backup:** copy the `data` folder. **Reset everything:** stop the server and delete the `data` folder
  (the `admin / admin123` account is created again on the next start).
* The data survives server restarts (`HostelTest` checks this).

---

## 9. Business rules and validation

All rules are enforced by the **server** (`HostelData`), so they apply to every client.

| Item | Rule |
|---|---|
| USN | 5-15 letters/digits, stored in capitals, must be unique |
| Phone / guardian phone | exactly 10 digits |
| Year | 1 to 4 |
| Room | number is unique (stored in capitals); capacity 1-6; type from the list; fee 0-1,000,000; floor 0-20 |
| Room update | capacity cannot go below the number of students living there |
| Room delete | only when the room is empty |
| Allotment | student must exist and have no room; room must have a free bed |
| Vacate / delete student | refused while fee dues are pending |
| Payment | month looks like `2026-12`; amount 1 to 10,000,000; mode from the list |
| Complaint | category from the list; description required, at most 300 characters |
| Password | at least 6 characters; old password must be correct to change it |
| Permissions | students can only use student commands and see only their own records |

---

## 10. Testing

Two automatic tests are included. Run both with `run-tests.bat` / `./run-tests.sh` (after compiling).

### `HostelTest` - 93 checks over real sockets
It starts a real server on a free port in a temporary folder, connects with real `Socket`s and tests:
login (right and wrong), every command of every section, validation errors, permission checks (a student
cannot use warden commands), the escaping of `|` and new lines, password change, **8 clients at the same time**,
deleting records, and **data surviving a server restart**.

Expected end of the output:
```
RESULT: 93 passed, 0 failed
ALL TESTS PASSED
```

### `UiDemo` - 24 checks on the real Swing screens
It creates the real login and main panels **without opening a window**, types into the text fields, clicks the
buttons and checks the effect on a real server (for example: "5 students added through the UI",
"double allotment is refused", "mismatching passwords are refused"). Every screen is saved as a picture into
`docs/screenshots/`.

```
RESULT: 24 passed, 0 failed
ALL UI CHECKS PASSED
```

---

## 11. Troubleshooting

| Problem | Reason | Solution |
|---|---|---|
| A `.bat` window opens and closes at once | zip not extracted, not compiled yet, or Java missing (the error disappears with the window) | extract the zip, run from Command Prompt in the folder, or use `run-all.bat` (it now pauses and shows the error) |
| `javac is not recognized` | JDK not installed or not in PATH | install a JDK (not only a JRE) and reopen the terminal |
| App says `Cannot reach the server: Connection refused` | server not running, wrong host or port | start the server first; check host and port on the login screen |
| Server says `Address already in use` | another program (or another copy of the server) uses port 6000 | close it, or start with another port: `java -cp out HostelServer 6001 data` and type 6001 in the app |
| Works on my computer, not on a friend's | firewall or wrong IP | use the server's real IP (not `localhost`); allow TCP port 6000 in the firewall; same Wi-Fi/LAN |
| `Invalid username or password` | wrong login | warden `admin / admin123`; student `USN / welcome123` (unless the password was changed) |
| "Clear the pending dues ... before vacating" | the student still owes money | record the payment in the Fees tab first |
| Window is empty / `HeadlessException` | running on a machine without a display (e.g. a server) | run `HostelApp` on a computer with a screen |
| Want to start fresh | - | stop the server and delete the `data` folder |

---

## 12. Viva questions and answers

1. **What is a socket?** One end of a two-way communication channel between two programs, identified by an IP address and a port number.
2. **Why TCP and not UDP?** Records and payments must arrive complete and in order. TCP guarantees that, UDP does not.
3. **Explain the server steps.** `socket()` creates the socket, `bind()` attaches it to a port, `listen()` starts waiting, `accept()` returns a connected socket for each client, then `read`/`write`, then `close`. In Java: `new ServerSocket()`, `bind(...)`, `accept()`, streams, `close()`.
4. **What does `accept()` return?** A new `Socket` connected to that one client. The `ServerSocket` itself keeps waiting for more clients.
5. **Why does the server create a thread for every client?** `accept()` and `readLine()` block. Without threads, one client would block all others.
6. **What is the backlog?** The length of the queue of clients that have connected but have not been accepted yet (50 here).
7. **What is a protocol? Which one did you design?** The agreed rules of the conversation. Mine is a line-based text protocol: `COMMAND|arg|arg` and `OK|n|message` + n rows or `ERR|message`.
8. **Why do you need message framing?** TCP is a stream of bytes with no message boundaries. I end every message with a new line, and escape `|` and new lines inside the data.
9. **Why `flush()`?** Output is buffered; without `flush()` the data may never leave the buffer and the other side waits forever.
10. **How does the server know who is logged in?** The connection stays open, and the `ClientHandler` thread keeps the user, role and USN in its fields after `LOGIN`.
11. **Where are the permissions checked and why?** On the server. A modified client could send any command, so the GUI cannot be trusted.
12. **What is a race condition and how did you avoid it?** Two threads changing the same data at once can corrupt it. All `HostelData` methods are `synchronized`; a test with 8 simultaneous clients checks it.
13. **How are passwords stored?** As SHA-256 of a random salt plus the password, never as plain text.
14. **Is the communication secure?** Not encrypted. For real use replace `ServerSocket`/`Socket` with `SSLServerSocket`/`SSLSocket` (TLS).
15. **What happens if the client disappears?** `readLine()` returns `null` or throws `SocketException`; the handler ends, the `finally` block logs it and the socket is closed. Silent clients are closed after 5 minutes.
16. **Why is there no database?** To keep the project dependency-free; `Table` stores each table in a text file. A real system would use MySQL/PostgreSQL through JDBC - only `HostelData` would change.
17. **How do you test a network program?** `HostelTest` starts a real server on a free port (`new HostelServer(0, ...)` - port 0 means "any free port") and uses real sockets.

---

## 13. Ideas to extend the project

* Encrypt the traffic with TLS (`SSLServerSocket`).
* Replace the text files with a real database (JDBC) - change only `HostelData`.
* Use a thread pool (`ExecutorService`) instead of one thread per client.
* Run network calls in a `SwingWorker` so the window never freezes on a slow network (right now calls are
  made directly from the button handlers, which is simpler and fine on a local network).
* Mess menu and attendance, leave/out-pass requests, fee receipts as PDF, SMS/e-mail reminders.
* Server push: let the server tell clients immediately when a new notice is posted.

---

## 14. Glossary

| Term | Meaning |
|---|---|
| **Backlog** | queue of clients waiting to be accepted |
| **Blocking** | a call that waits until something happens (`accept`, `readLine`) |
| **Client / Server** | the program that asks / the program that answers and owns the data |
| **Framing** | marking where one message ends in a byte stream |
| **IP address** | address of a computer on a network |
| **Port** | number that selects the program on a computer |
| **Protocol** | agreed rules of a conversation |
| **Race condition** | wrong result caused by the unlucky timing of threads |
| **Salt** | random text added to a password before hashing |
| **Session** | what the server remembers about one connection (user, role) |
| **Socket** | one end of a network connection |
| **TCP** | reliable, ordered, connection-oriented transport |
| **Thread** | an independent flow of execution inside a program |
| **UTF-8** | character encoding that can store every language |
