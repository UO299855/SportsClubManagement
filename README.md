<h1 align="center">Sports Club Management</h1>

<p align="center"><i>Software Process Engineering · University of Oviedo</i></p>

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

**Sports Club Management** is a desktop application for managing the facilities, members and activities of a sports club. It provides dedicated areas for members, employees, administrators and auditors.

The club manages shared facilities such as swimming pools, gyms and sports courts. Members use vouchers to book facilities and can enrol in courses, while external customers can rent facilities. Employees report and handle incidents that affect the club. For a facility incident, the assigned employee can issue a **repair order**: a record of the planned maintenance work and its estimated duration. The facility is unavailable during the repair, so overlapping bookings, course sessions and rentals may be cancelled. Affected members can receive voucher compensation, and refunds for external customers require administrator approval. Auditors can review the resulting records.

- Members can book facilities, manage vouchers and view their courses.
- Employees can manage incidents, repair orders and leave requests.
- Administrators can manage club operations, including courses, receipts and third-party rentals.
- Auditors can review records of club activity.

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
- [License](#license)

## Features

| Profile | Main features |
| --- | --- |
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

The initial window opens the employee, member and auditor applications. The employee application displays the appropriate area for the selected profile.

```mermaid
flowchart TD
    Start["Initial window"]
    Start --> Staff["Employee application"]
    Start --> Members["Member application"]
    Start --> Audit["Auditor application"]
    Staff --> Admin["Administrator area"]
    Staff --> Employee["Employee, trainer and data manager area"]
    Admin --> Operations["Club operations, rentals and statistics"]
    Employee --> Incidents["Incidents, repair orders and leave"]
    Members --> Bookings["Bookings, vouchers and courses"]
    Audit --> Records["Incidents, income and cancellation records"]
```

## Technologies

- **Java 17** and **Maven**.
- **Swing** for the desktop interface, with JavaFX components and FlatLaf.
- **Leaflet 1.9.4** and **JavaScript** for the interactive facility map, displayed through a JavaFX WebView and using OpenStreetMap tiles.
- **H2** as the local database and JDBC for data access.
- **JUnit** and **Mockito** for testing; **JaCoCo** for coverage reports.

## Requirements

- JDK 17 and Maven. An IDE that supports Maven projects, such as IntelliJ IDEA or Eclipse, makes it easier to run the application.
- A graphical desktop environment.
- An Internet connection to download Maven dependencies the first time and to load Leaflet and OpenStreetMap tiles for the map.

## Getting started

1. Clone the repository and enter its directory:

   ```bash
   git clone https://github.com/UO299855/IPS2026-PL42.git
   cd IPS2026-PL42
   ```

2. Open the project in your IDE and import it as a Maven project using `pom.xml`. Configure JDK 17 and wait for the dependencies to load.
3. Run the `main` method of `ips.clubmanagement.ui.AppSwingMain`, located at `src/main/java/ips/clubmanagement/ui/AppSwingMain.java`, with the project root as the working directory.
4. In the initial window, click **Rellenar la BBDD** (populate the database) to create the tables and load the example data. This button also resets the database, so use it only if you want to replace its current contents.
5. Open the employee, member or auditor application using the corresponding button. Select a profile from the list and click **Iniciar sesión** (sign in).

Profile selection is intended for demonstration: users are selected from a list and no password is requested.

## Demo profiles and data

After populating the database, you can select profiles such as:

| Application | Profile | Use |
| --- | --- | --- |
| Employees | `Administrador` | Club administration, courses, incidents and rentals. |
| Employees | `Fernando` | Employee with an assigned incident at the gym. |
| Employees | `Hugo` | Employee with an assigned incident and an open repair order. |
| Employees | `Laura` | Trainer profile. |
| Employees | `Bruno Martin` | Data manager profile. |
| Members | `Carlos García` | Example member. |
| Members | `Laura Martínez` | Member with a gym voucher and an upcoming booking. |
| Members | `Berta García` | Member with course, booking and personal data records. |
| Auditors | `Auditor` | Demo profile for reviewing audit records. |

[`populate.sql`](src/main/resources/sqlScripts/populate.sql) also includes facilities, courses, bookings, incidents, repair orders and third-party rentals. Some dates are relative to when the data is loaded, so records may change status as time passes. The example data includes past rentals awaiting inspection, which can be reviewed from the administrator's rental area.

## Database

The connection is configured in [`db.properties`](src/main/resources/config/db.properties). By default, the application uses a local H2 database at `./AppDB`, relative to the working directory.

- **Resetear la BBDD** (reset the database) runs `reset.sql` and configures the triggers, leaving an empty schema.
- **Rellenar la BBDD** (populate the database) recreates the schema, configures the triggers and runs `populate.sql` to load example data.
- **Inspeccionar la BBDD** (inspect the database) opens the H2 console for querying data.

**Resetting or populating removes the existing data from the configured database.** If you need to keep it, use a copy before choosing either option. The migration scripts in `sqlScripts` are intended for adapting existing databases and are not run automatically by these buttons.

## Project structure

```text
src/
├── main/
│   ├── java/ips/clubmanagement/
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

- **Presentation (`ui`)**: Swing windows and panels collect user input and display results. The facility map uses Leaflet in a JavaFX WebView, with a Java bridge for communication between the map and the desktop interface.
- **Business logic (`model`)**: entities represent club data, while services coordinate operations such as bookings and repair orders. Many operations are implemented as commands that validate the request and apply the relevant rules.
- **Data access (`db`)**: gateways execute SQL queries and return data to the business layer. Query definitions are stored in `.properties` files, while H2 stores the application data locally.
- **Resources**: configuration, map files and SQL scripts are kept under `src/main/resources`. The scripts define the schema, database triggers and example data.

For example, when an employee issues a repair order, the interface passes the request to the incident service. The command checks the incident and employee, records the order and processes affected activities through related commands and gateways. The command executor commits the transaction when it succeeds and rolls it back if an error occurs.

```mermaid
flowchart LR
    User["Club user"] --> UI["Desktop interface<br/>Swing / JavaFX"]
    UI --> Map["Facility map<br/>Leaflet / WebView"]
    Map --> Tiles["OpenStreetMap tiles"]
    UI --> Services["Business services"]
    Services --> Commands["Commands<br/>and transactions"]
    Commands --> Gateways["Data gateways"]
    Queries["SQL query files"] -.-> Gateways
    Gateways --> DB[("H2 database")]
    Scripts["Schema, triggers<br/>and example data"] -.-> DB
```

## Data model

The diagram below shows the main relationships between facilities, bookings and repairs. It is an overview; [`reset.sql`](src/main/resources/sqlScripts/reset.sql) defines the complete schema and its constraints.

```mermaid
erDiagram
    FACILITY ||--o{ INCIDENT : has
    INCIDENT ||--o{ REPAIR_ORDER : has
    REPAIR_ORDER ||--o{ REPAIR_ORDER_EXTENSION : has
    FACILITY ||--o{ RESERVATION : hosts
    RESERVATION ||--o{ RESERVATION_MEMBER : includes
    CLUB_MEMBER ||--o{ RESERVATION_MEMBER : participates
    RESERVATION ||--o{ RESERVATION_CANCELLATION : records
    VOUCHER ||--o{ VOUCHER_USE : records
    FACILITY ||--o{ COURSE : hosts
    FACILITY ||--o{ FACILITY_RENTAL : hosts
    EXTERNAL_CUSTOMER ||--o{ FACILITY_RENTAL : rents
```

A more detailed project diagram is available in [`Sprint_III.svg`](src/main/resources/db_model/Sprint_III.svg).

## Tests

To run the tests from the project root:

```bash
mvn test
```

The Maven configuration uses an in-memory H2 database for tests. Results are generated in `target/surefire-reports` and the coverage report in `target/site/jacoco-ut`.

## License

The project includes an MIT license. See [LICENSE](LICENSE) for its terms and copyright notice.
