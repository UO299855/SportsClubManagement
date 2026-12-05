# Contributing to Sports Club Management

Thank you for contributing. The [README](README.md) describes the project, its requirements and how to run the application.

## Getting started

1. Clone the repository and open it as a Maven project using JDK 17.
2. Update your local `main` branch and create a branch for your change:

   ```bash
   git switch main
   git pull origin main
   git switch -c feature/short-description
   ```

3. Make your changes on the new branch.

## Making changes

- Follow the existing architecture and conventions for the part of the project you are changing.
- Keep changes focused and preserve existing behaviour unless the task calls for changing it.
- Add or update tests when they are needed to verify the change. Update the documentation when relevant.
- Do not commit local databases, generated files, IDE settings or personal data.

The application's **Resetear la BBDD** and **Rellenar la BBDD** buttons recreate the configured database. Use a separate database or a copy when you need to preserve existing data.

## Checking your work

Run the project tests from the repository root:

```bash
mvn test
```

Maven is configured to use an in-memory H2 database for the tests. Review the results in `target/surefire-reports` and include any relevant manual checks when describing your changes.

## Submitting changes

1. Review your changes with `git status` and `git diff`.
2. Commit them with a clear message and push your branch to the remote repository.
3. Open a pull request describing the change, why it is needed and how it was checked. Mention any limitations or pending work.
