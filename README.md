# Sports Club Management

A desktop application for managing the facilities, members and activities of a sports club. The project was developed for the **Software Process Engineering** course at the University of Oviedo.

The application provides dedicated areas for members, employees, administrators and auditors. It supports tasks such as booking facilities, organising courses, managing incidents and reviewing club activity.

## Contents

- [Features](#features)
- [Technologies](#technologies)
- [Requirements](#requirements)
- [Getting started](#getting-started)
- [Demo profiles and data](#demo-profiles-and-data)
- [Database](#database)
- [Project structure](#project-structure)
- [Tests](#tests)
- [Team](#team)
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

## Technologies

- **Java 17** and **Maven**.
- **Swing** for the desktop interface, with JavaFX components and FlatLaf.
- **H2** as the local database and JDBC for data access.
- **JUnit** and **Mockito** for testing; **JaCoCo** for coverage reports.

## Requirements

- JDK 17 and Maven. An IDE that supports Maven projects, such as IntelliJ IDEA or Eclipse, makes it easier to run the application.
- A graphical desktop environment.
- An Internet connection to download Maven dependencies the first time.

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

[`populate.sql`](src/main/resources/sqlScripts/populate.sql) also includes facilities, courses, bookings, incidents, repair orders and third-party rentals. Some dates are relative to when the data is loaded, so records may change status as time passes. The seed includes completed rentals awaiting inspection, which can be reviewed from the administrator's rental area.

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

The interface uses business services, which access the database through gateways. Commands encapsulate business operations.

## Tests

To run the tests from the project root:

```bash
mvn test
```

The Maven configuration uses an in-memory H2 database for tests. Results are generated in `target/surefire-reports` and the coverage report in `target/site/jacoco-ut`.

## Team

- Andrés Fernández-Junquera Fernández
- Javier Ortín Rodenas
- Jorge Gota Ortín
- Bruno Martín Rivera

## License

The project includes an MIT license. See [LICENSE](LICENSE) for its terms and copyright notice.
