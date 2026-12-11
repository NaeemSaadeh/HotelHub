# HotelHub

Advanced Software Engineering - Final Project
An-Najah National University

Java 17 console application with Receptionist, Housekeeping and Manager menus. The application uses in-memory repositories and simulated payment, email and SMS providers. Data is cleared when the application exits.

## Build and test

From the repository root, with JDK 17 and Maven installed:

```sh
java -version
mvn -v
mvn -f hotelhub-app/pom.xml clean test
java -cp hotelhub-app/target/classes hotelhub.Main
```

Use JDK 17 for the documented setup; Maven should also use that JDK. The final integrated build on `main` was tested on 11 December 2026: 43 JUnit tests passed, with zero failures, errors or skipped tests. The suite includes an acceptance-runner test covering all 24 Appendix A scenarios. The console acceptance runner also passed all 24 scenarios during integration.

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

Run the tests again after source changes to compile the latest version before launching the application. In IntelliJ IDEA, open `hotelhub-app/pom.xml` as a Maven project, select JDK 17, and run `clean` followed by `test` under Maven > Lifecycle. Run `hotelhub.Main` to start the application. In Eclipse, import the same POM as an existing Maven project and run `hotelhub.Main` as a Java Application. Use the repository root or `hotelhub-app` as the working directory.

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

Without a date argument, the application uses the current date. New arrivals before that date are rejected; arrivals today or in the future are allowed if dates and availability are valid. This is an additional booking-date validation rule, not an instructor change request. Check-in itself must occur on the arrival date. A phone number is optional.

## Project layout

- `hotelhub-app/src/main/java`: production code; `Main` creates and connects infrastructure.
- `hotelhub-app/src/test/java`: normal Maven/JUnit tests using real booking classes.
- `hotelhub-app/src/isolated-test`: preserved earlier Noor-only test fixtures; excluded from the normal Maven build.
- `docs/team-analysis.md`: combined legacy diagnosis (Part A).
- [`docs/team-uml-draft.drawio`](docs/team-uml-draft.drawio): integrated 17-page team UML, updated after module review (open with diagrams.net).
- [`docs/pattern-justifications.md`](docs/pattern-justifications.md): justification and focused UML views for all eight required patterns, including Command.
- [`docs/team-statements.md`](docs/team-statements.md): team contributions and AI usage declarations.
- `docs/kinda-uml-draft.drawio`: payment/refund, observers/housekeeping, payment repositories and audit/exception diagrams.
- `docs/shared-contracts.md`: original team contracts and provisional decisions.
- `docs/kinda-local-integration.md`: local integration provenance, checks and remaining team-review items.

The team integration was reviewed and merged into `main` through [pull request #9](https://github.com/NaeemSaadeh/HotelHub/pull/9). The integrated UML and documentation are linked above. According to the team's latest instructor update, no Part D change request will be issued. No artificial change request or change-impact report has been added. Follow the instructor's final submission instructions for the UML/design document format and release tags.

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
