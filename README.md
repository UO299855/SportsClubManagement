<h1 align="center">Sports Club Management</h1>

<p align="center"><i>A desktop application for sports club management</i></p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17-b07219?style=for-the-badge&amp;logo=openjdk&amp;logoColor=white" alt="Java 17" />
  <img src="https://img.shields.io/badge/Swing-Desktop-4e6eac?style=for-the-badge" alt="Swing desktop application" />
  <img src="https://img.shields.io/badge/Leaflet-1.9.4-199900?style=for-the-badge&amp;logo=leaflet&amp;logoColor=white" alt="Leaflet 1.9.4" />
  <img src="https://img.shields.io/badge/H2-2.3.232-4479A1?style=for-the-badge" alt="H2 2.3.232" />
  <img src="https://img.shields.io/badge/Maven-Build-C71A36?style=for-the-badge&amp;logo=apachemaven&amp;logoColor=white" alt="Maven" />
  <img src="https://img.shields.io/badge/Tests-JUnit-25A162?style=for-the-badge" alt="JUnit tests" />
  <img src="https://img.shields.io/badge/License-MIT-green?style=for-the-badge" alt="MIT license" />
</p>

<p align="center">
  <a href="#features">Features</a> ·
  <a href="#navigation">Navigation</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#data-model">Data model</a> ·
  <a href="#getting-started">Getting started</a> ·
  <a href="#tests">Tests</a>
</p>

## Project overview

**Sports Club Management** is a desktop application for managing the facilities, members and activities of a sports club. It provides dedicated areas for members, employees, administrators and auditors. A single sign-in form authenticates employees, members and auditors, and opens the area that corresponds to the account.

The club manages shared facilities such as swimming pools, gyms and sports courts. Members use vouchers to book facilities and can enrol in courses, while external customers can rent facilities. Employees report and handle incidents that affect the club. For a facility incident, the assigned employee can issue a **repair order**: a record of the planned maintenance work and its estimated duration. The facility is unavailable during the repair, so overlapping bookings, course sessions and rentals may be cancelled. Affected members can receive voucher compensation, and refunds for external customers require administrator approval. Auditors can review the resulting records.

- Members can book facilities, manage vouchers and view their courses.
- Employees can manage incidents, repair orders and leave requests.
- Administrators can manage club operations, including courses, receipts and third-party rentals.
- Auditors can review records of club activity.
- Employees, members and auditors sign in with a global username and password. The application opens the area that matches the account.

## Team

- Andrés Fernández-Junquera Fernández
- Javier Ortín Rodenas
- Jorge Gota Ortín
- Bruno Martín Rivera

## Contents

- [Project overview](#project-overview)
- [Features](#features)
- [Screenshots](#screenshots)
- [Navigation](#navigation)
- [Technologies](#technologies)
- [Requirements](#requirements)
- [Getting started](#getting-started)
- [Demo profiles and data](#demo-profiles-and-data)
- [Database](#database)
- [Project structure](#project-structure)
- [Architecture](#architecture)
- [Data model](#data-model)
- [Tests](#tests)
- [Cite us](#cite-us)
- [License](#license)

## Features

| Profile | Main features |
| --- | --- |
| All users | Sign in with a username and password. The application opens the administrator, employee, member or auditor area according to the account. |
| Member | Explore the facility map, purchase and view vouchers, make and cancel bookings, view courses and submit requests concerning personal data. |
| Employee | Report and view incidents, manage assigned incidents and their repair orders, request leave and view notifications. |
| Trainer | Access the employee area and view assigned courses. |
| Administrator | Manage employees, members, teams, courses, incidents, receipts, third-party rentals and leave requests; view statistics. |
| Data manager | Manage personal data requests from the employee area. |
| Auditor | Review activity related to incidents, facility use, income, cancellations and personal data requests. |

Club processes include booking cancellations and their compensation records, as well as issuing, extending and closing repair orders. Repairs can affect bookings, courses and third-party rentals.

## Screenshots

Screenshots of the desktop application are not currently included in the repository.

## Navigation

The application has two entry points:

- `clubmanagement.ui.AppLoginMain` is the normal entry point. It prepares the database if it has not been populated yet and shows the sign-in dialog directly. When the session is closed, it returns to sign-in.
- `clubmanagement.ui.AppSwingMain` is the developer entry point. Its launcher offers reset, populate and inspect database actions in addition to sign-in.

Every profile, including the auditor, signs in with a username and password. The application opens the area that matches the account.

```mermaid
flowchart TD
    Start["Sign in<br/>username + password"]
    Start --> Staff["Employee application"]
    Start --> Members["Member application"]
    Start --> Audit["Auditor application"]
    Staff --> Admin["Administrator area"]
    Staff --> Employee["Employee, trainer and data manager area"]
    Admin --> Operations["Club operations, rentals and statistics"]
    Employee --> Incidents["Incidents, repair orders and leave"]
    Members --> Bookings["Bookings, vouchers and courses"]
    Audit --> Records["Incidents, income and cancellation records"]
    Staff -->|Close session| Start
    Members -->|Close session| Start
    Audit -->|Close session| Start
```

## Technologies

- **Java 17** and **Maven**.
- **Swing** for the desktop interface, with JavaFX components and FlatLaf.
- **Leaflet 1.9.4** and **JavaScript** for the interactive facility map, displayed through a JavaFX WebView and using OpenStreetMap tiles.
- **H2** as the local database and JDBC for data access.
- **PBKDF2 with HMAC-SHA256** from the JDK for password hashing.
- **JUnit** and **Mockito** for testing; **JaCoCo** for coverage reports.

## Requirements

- JDK 17 and Maven. An IDE that supports Maven projects, such as IntelliJ IDEA or Eclipse, makes it easier to run the application.
- A graphical desktop environment.
- An Internet connection to download Maven dependencies the first time and to load Leaflet and OpenStreetMap tiles for the map.

## Getting started

1. On GitHub, use **Code** to copy the repository URL. Clone it with Git or your IDE, then open the cloned directory.
2. Open the project in your IDE and import it as a Maven project using `pom.xml`. Configure JDK 17 and wait for the dependencies to load.
3. Run the `main` method of `clubmanagement.ui.AppLoginMain`, located at `src/main/java/clubmanagement/ui/AppLoginMain.java`, with the project root as the working directory.
4. The first time, the application creates the tables and loads the example data automatically, then shows the sign-in dialog.
5. Enter a demo username and the password `demo1234`. The auditor profile uses the username `auditor`.

To reset, populate or inspect the database, run `clubmanagement.ui.AppSwingMain` instead. Its **Rellenar la BBDD** (populate) action also resets the database, so use it only if you want to replace its current contents.

Usernames are global, case-insensitive and ignore surrounding spaces. All demo accounts use the password `demo1234`.

## Demo profiles and data

After populating the database, sign in with a username and password. All demo accounts use the password `demo1234`.

| Application | Profile | Username | Use |
| --- | --- | --- | --- |
| Employees | `Administrador` | `admin` | Club administration, courses, incidents and rentals. |
| Employees | `Fernando` | `fernando` | Employee with an assigned incident at the gym. |
| Employees | `Hugo` | `hugo` | Employee with an assigned incident and an open repair order. |
| Employees | `Laura` | `laura` | Trainer profile. |
| Employees | `Bruno Martin` | `bruno.martin` | Data manager profile. |
| Members | `Carlos García` | `carlos.garcia` | Example member. |
| Members | `Laura Martínez` | `laura.martinez` | Member with a gym voucher and an upcoming booking. |
| Members | `Berta García` | `berta` | Member with course, booking and personal data records. |
| Auditors | `Auditor` | `auditor` | Review incidents, income, cancellations and personal data requests. |

Every employee and member in the sample data has an account, and there is a single `auditor` account. The username is the first name in lower case; if that name is already taken, it is `first.last` (for example, `carlos` is the employee and `carlos.garcia` the member).

[`populate.sql`](src/main/resources/sqlScripts/populate.sql) also includes facilities, courses, bookings, incidents, repair orders and third-party rentals. Some dates are relative to when the data is loaded, so records may change status as time passes. The example data includes past rentals awaiting inspection, which can be reviewed from the administrator's rental area.

## Database

The connection is configured in [`db.properties`](src/main/resources/config/db.properties). By default, the application uses a local H2 database at `./AppDB`, relative to the working directory.

- **Resetear la BBDD** (reset the database) runs `reset.sql` and configures the triggers, leaving an empty schema.
- **Rellenar la BBDD** (populate the database) recreates the schema, configures the triggers and runs `populate.sql` to load example data.
- **Inspeccionar la BBDD** (inspect the database) opens the H2 console for querying data.

These actions are available from the developer entry point (`AppSwingMain`). The normal entry point uses `database-state.properties` to remember whether the database has already been populated. Both entry points update this value when the database is reset or populated.

Credentials are stored in the `app_user` table. Each row belongs to exactly one employee, member or auditor, and passwords are stored as PBKDF2 hashes rather than plain text.

**Resetting or populating removes the existing data from the configured database.** If you need to keep it, use a copy before choosing either option. The migration scripts in `sqlScripts` are intended for adapting existing databases and are not run automatically by these buttons.

## Project structure

```text
src/
├── main/
│   ├── java/clubmanagement/
│   │   ├── db/              Data access, gateways and triggers
│   │   ├── model/           Entities, services and business logic
│   │   └── ui/              Application windows and panels
│   └── resources/
│       ├── config/          Database configuration
│       ├── queries/         Gateway SQL queries
│       └── sqlScripts/      Schema creation, triggers and example data
└── test/java/               Project tests
```

## Architecture

The application separates the user interface, business logic and data access:

- **Presentation (`ui`)**: Swing windows and panels collect user input and display results. The normal entry point opens a modal sign-in dialog and, after a successful sign-in, opens the employee, member or auditor application. Closing the session or the application window returns to sign-in. The facility map uses Leaflet in a JavaFX WebView, with a Java bridge for communication between the map and the desktop interface.
- **Business logic (`model`)**: entities represent club data, while services coordinate operations such as sign-in, bookings and repair orders. Many operations are implemented as commands that validate the request and apply the relevant rules. Authentication commands verify PBKDF2 password hashes and load the corresponding employee, member or auditor profile.
- **Data access (`db`)**: gateways execute SQL queries and return data to the business layer. Query definitions are stored in `.properties` files, while H2 stores the application data locally. The `app_user` gateway provides the credential and profile lookup used during sign-in.
- **Resources**: configuration, map files and SQL scripts are kept under `src/main/resources`. The scripts define the schema, database triggers and example data.

For example, when an employee issues a repair order, the interface passes the request to the incident service. The command checks the incident and employee, records the order and processes affected activities through related commands and gateways. The command executor commits the transaction when it succeeds and rolls it back if an error occurs.

```mermaid
flowchart LR
    User["Club user"] --> UI["Desktop interface<br/>Swing / JavaFX"]
    UI --> Auth["Sign-in dialog<br/>PBKDF2"]
    UI --> Map["Facility map<br/>Leaflet / WebView"]
    Map --> Tiles["OpenStreetMap tiles"]
    Auth --> Services["Business services"]
    UI --> Services
    Services --> Commands["Commands<br/>and transactions"]
    Commands --> Gateways["Data gateways"]
    Queries["SQL query files"] -.-> Gateways
    Gateways --> DB[("H2 database")]
    Scripts["Schema, triggers<br/>and example data"] -.-> DB
```

## Data model

The [editable data model](src/main/resources/db_model/Data_Model.xml) is a diagrams.net XML file based on [`reset.sql`](src/main/resources/sqlScripts/reset.sql). It contains a complete diagram and detailed views grouped by area. The `APP_USER` table stores credentials and links each account to exactly one employee, member or auditor. See `reset.sql` for the complete constraints and indexes.

## Tests

To run the tests from the project root:

```bash
mvn test
```

The Maven configuration uses an in-memory H2 database for tests. The authentication tests cover password hashing, employee, member and auditor sign-in, inactive or anonymised accounts, credential creation and duplicate usernames. Results are generated in `target/surefire-reports` and the coverage report in `target/site/jacoco-ut`.

### Coverage and mutation testing

- **JaCoCo** runs with `mvn test`; the HTML report is in `target/site/jacoco-ut/index.html`. The CI workflow prints a summary of it in the build log and publishes the full report as the `coverage-report` artifact.
- **PIT** (mutation testing) is run on demand, because it is slow:

  ```bash
  mvn test-compile org.pitest:pitest-maven:mutationCoverage
  ```

  The report is in `target/pit-reports/index.html`. It mutates `model`, `db`, `util` and `factory`; the Swing/JavaFX interface is not unit tested and is excluded. CI runs it in a separate `mutation` job and publishes the `pit-report` artifact.
- Tests run in the same JVM (no per-scenario subprocesses) so that both tools can measure them. Keep new tests that way.

## Cite us

If you use this software, please cite it as below (the same metadata is in [`CITATION.cff`](CITATION.cff); GitHub shows a
*Cite this repository* button with it):

> Fernández-Junquera Fernández, A., Ortín Rodenas, J., Gota Ortín, J., & Martín Rivera, B. (2026). *Sports Club Management* (version 3.0.1) [Computer software]. https://github.com/UO299855/SportsClubManagement

```bibtex
@software{FernandezJunquera2026SportsClubManagement,
  author  = {Fernández-Junquera Fernández, Andrés and Ortín Rodenas, Javier and Gota Ortín, Jorge and Martín Rivera, Bruno},
  title   = {{Sports Club Management}},
  version = {3.0.1},
  year    = {2026},
  url     = {https://github.com/UO299855/SportsClubManagement},
  license = {MIT}
}
```

## License

The project includes an MIT license. See [LICENSE](LICENSE) for its terms and copyright notice.
