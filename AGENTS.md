# Agent guidance

## Project facts

The following points are verified from the repository unless marked as a TODO.

- This is a Java command line application built with Maven (`pom.xml`), with Maven coordinates `io.github.progoza:helper:1.0-SNAPSHOT`.
- The compiler plugin is configured for Java 21 (`source` and `target` 21).
- The main and only application workflow is rentcalc, a tenant rent and utility statement calculator. `io.github.progoza.helper.RentcalcApp` is the command line entry point and can be launched without an application-name argument. It recognizes the optional `-silent` and `-S` flags.
- Source is organized under `src/main/java/io/github/progoza/helper`: `RentcalcApp` coordinates the workflow, `ui` contains the console implementation, and `rentcalc` contains the shared `StatementPrompts` interaction contract, workflow service, calculation, persistence, Markdown export and model classes.
- The architecture is a small CLI application with an injectable interaction contract: `RentcalcApp` coordinates persistence and report generation through `StatementPrompts`; `StatementService` owns statement-editing loops and domain model construction through the same contract; `ConsoleRentcalcUserInterface` renders prompts using summary/input records and parses terminal input; `Calculator` performs calculations; `LoadSave` reads/writes JSON files; and `MarkdownExport` generates Markdown/Pandoc-oriented output. Lombok getters/setters are used on models.
- Dependencies in `pom.xml` are Lombok 1.18.36 (provided), Jackson Databind 2.17.0, Jackson JSR-310 2.17.0, JUnit Jupiter Engine 5.11.4 (test), and AssertJ 3.26.3 (test). Do not add a framework or dependency without a concrete need.
- Rent statements are persisted as JSON files using Jackson and the Java Time module. There is no database or database migration layer in the repository. Do not describe JSON persistence as a database.
- No REST API, web framework, SQL/JDBC use, or service integration is present in the scanned repository. The shell script `script/h-rentcalc.sh` invokes the Java CLI and then Pandoc to create a PDF; this is the observed external tool integration.
- Tests are under `src/test/java`. Existing coverage is a trivial `AppTest` and `CalculatorTest` cases for month names and cost calculations. No integration-test framework or integration tests were found.
- The code uses packages by feature, Java `BigDecimal` for monetary and meter calculations, `LocalDate` for statement dates, and interactive `Scanner` input. Output and errors are mostly handled by `System.out` and unchecked exceptions; no logging framework was found.
- `Settings` returns hardcoded filesystem paths for statement data under `/Volumes/home` and `/tmp` for Markdown output. The Markdown contains hardcoded font paths. No environment-variable or config-file management was found.
- A user-confirmed domain rule: for a given apartment, only one statement is made in a month; saving another statement for that same apartment/month intentionally overwrites the corresponding monthly file. Preserve this behavior unless the user changes the rule.

## TODOs and unverified details

- TODO: Confirm the intended supported operating systems and the expected Java/Maven versions used in deployment. `install.sh` has separate Linux and macOS branches, while the rentcalc wrapper checks for a `/Volumes/home` mount.
- TODO: Confirm whether the current hardcoded data, Markdown, and font paths are intentional deployment configuration or should eventually become configurable.
- The repository does not establish a formal logging policy or API contract. Avoid inventing one.

## Safe change rules

- Preserve existing user-visible behavior and stored JSON compatibility unless the task explicitly asks to change it. Treat the confirmed same-apartment, same-month overwrite behavior as intentional.
- Follow the existing package and class responsibilities. Keep UI interaction behind `RentcalcUserInterface`, statement edit rules in `StatementService`, calculations in `Calculator`, file persistence in `LoadSave`, and document rendering in `MarkdownExport` unless there is a specific reason to adjust those boundaries.
- Avoid unrelated refactors and avoid adding dependencies when the existing JDK and libraries can do the job.
- Add or update tests for new functionality and changed calculation behavior. Keep monetary calculations in `BigDecimal` and make rounding choices explicit.
- Do not perform destructive changes to stored statement data, bulk rewrites, or data migrations without explicit user approval. The intentional replacement of an existing same-month statement is an established application rule; preserve it when implementing the existing flow.
- Do not expose credentials, secrets, private tenant data, or sensitive local paths in logs, examples, commits, or generated documentation. No credentials were identified in the repository scan.
- Validate user input and filesystem assumptions in the narrowest relevant layer when changing those areas; preserve clear error context and the existing unchecked-exception approach unless asked to change error handling.
- Before substantial changes, provide a short implementation plan describing the behavior to change, files likely to be touched, and how it will be checked. For small, self-contained edits, a plan can be brief.
- After each task, report the modified files and the checks/tests run, including any checks not run and why.

## Build, run, and test

Run commands from the repository root with Java 21 and Maven available:

```sh
mvn clean package
mvn test
```

The Maven project declares `io.github.progoza.helper.RentcalcApp` as the Java source entry point in code; no explicit `mainClass` packaging configuration was found. Run the rent calculator from compiled classes and the dependency jars copied to `target/libs` by the Maven `prepare-package` phase:

```sh
java -cp 'target/classes:target/libs/*' io.github.progoza.helper.RentcalcApp
```

On Windows, use `;` instead of `:` in the classpath. The repository wrapper is `script/h-rentcalc.sh`; it expects the installed jar layout under `~/.local/bin/jar`, a mounted `/Volumes/home`, and Pandoc. `install.sh` runs `mvn clean install` and installs that wrapper on Linux; its macOS branch installs `h-backupdocs.sh` instead. Check these host assumptions before relying on the scripts.

`mvn test` runs the existing JUnit 5 tests through Surefire. Add tests alongside the related package under `src/test/java`.
