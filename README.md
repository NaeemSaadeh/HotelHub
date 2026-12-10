# HotelHub

Advanced Software Engineering - Final Project
An-Najah National University

Java 17 console application with Receptionist, Housekeeping and Manager menus. The current local implementation uses in-memory repositories and simulated payment, email and SMS providers. Data is cleared when the application exits.

## Build and test

From the repository root, with JDK 17 and Maven installed:

```sh
java -version
mvn -v
mvn -f hotelhub-app/pom.xml test
java -cp hotelhub-app/target/classes hotelhub.Main
```

Both version commands should report Java 17. The current suite contains 41 passing JUnit test methods, including an acceptance-runner test covering all 24 Appendix A scenarios.

On Windows, the project includes PowerShell helpers:

```powershell
.\hotelhub-app\run-tests.ps1
.\hotelhub-app\run-app.ps1
```

The helpers use portable tools from a sibling `hotelhub-tools` directory when available. That directory is local tooling and is not included in Git. On another computer, provide the actual installed paths:

```powershell
.\hotelhub-app\run-tests.ps1 -JdkHome 'C:\Tools\jdk-17' -MavenHome 'C:\Tools\apache-maven'
.\hotelhub-app\run-app.ps1 -JdkHome 'C:\Tools\jdk-17'
```

Run the tests again after source changes to compile the latest version before launching the application. In Eclipse, import `hotelhub-app/pom.xml` as an existing Maven project, select JDK 17, refresh the project, and run `hotelhub.Main` as a Java Application. Use the repository root or `hotelhub-app` as the working directory.

## Console and acceptance scenarios

- `1`: Receptionist: create, pay, check in, check out, cancel, no-show, list bookings, undo and redo.
- `2`: Housekeeping: list tasks and mark rooms cleaned.
- `3`: Manager: switch pricing/payment providers, show and export monthly reports.
- `4`: Run all 24 acceptance scenarios and show expected and actual results. They use separate in-memory data and fixed clocks without changing the live session's bookings.
- `5`: Show the current session's audit log.
- `0`: Exit.

For a fixed demonstration date:

```powershell
.\hotelhub-app\run-app.ps1 -Today 2026-03-10
```

Equivalent Java invocation:

```sh
java -cp hotelhub-app/target/classes hotelhub.Main rooms.txt 2026-03-10
```

Without a date argument, the application uses the current date. New arrivals before that date are rejected; arrivals today or in the future are allowed if dates and availability are valid. This additional rule was requested locally; it is not the instructor's Part D change request. Check-in itself must occur on the arrival date. A phone number is optional.

## Project layout and review status

- `hotelhub-app/src/main/java`: production code; `Main` creates and connects infrastructure.
- `hotelhub-app/src/test/java`: normal Maven/JUnit tests using real booking classes.
- `hotelhub-app/src/isolated-test`: preserved earlier Noor-only test fixtures; excluded from the normal Maven build.
- `docs/team-uml-draft.drawio`: team UML draft, including the updated Kinda pages. The remaining team pages need a final consistency review against the local integration changes.
- `docs/kinda-uml-draft.drawio`: payment/refund, observers/housekeeping, payment repositories and audit/exception diagrams.
- `docs/shared-contracts.md`: original team contracts and provisional decisions.
- `docs/kinda-local-integration.md`: local integration provenance, checks and remaining team-review items.

The class diagrams remain editable review drafts. The final design PDF, pattern justifications, contribution statement, AI Usage Statement, instructor change request, Change Impact Report and release tags remain team deliverables. This work is prepared on `feature/payment` for team review; publishing that branch does not merge it into `main` or change other feature branches.

## Original supplied files

The original legacy source and payment SDK are preserved unchanged.

## 1. legacy-hotel/  (Part A)

The old hotel booking system you must diagnose. It compiles and runs as it is:

    cd legacy-hotel
    javac *.java
    java Main

Do NOT fix or extend this code. Study it, find its design problems (Part A),
and build your new system in a separate project.

## 2. payment-sdk/  (Part C - Adapter pattern)

Two "third-party" payment libraries with different, incompatible APIs:

- com.thirdparty.PayFastClient     - amounts in cents, returns error codes
                                     (declines payments above 5,000.00)
- com.thirdparty.GlobalPayGateway  - BigDecimal amounts, throws exceptions
                                     (declines payments above 3,000.00)

The supplied SDK classes are copied unchanged to `hotelhub-app/src/main/java/com/thirdparty`. Adapters use their original APIs.

## 3. rooms.txt  (Part C - Factory Method)

The hotel's rooms. Your system must load its rooms from this file at startup.
Format: TYPE;ROOM_NUMBER[;STATUS]   Lines starting with # are comments.
The acceptance scenarios in the project PDF (Appendix A) use these rooms.
