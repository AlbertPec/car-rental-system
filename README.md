# Car Rental System

A simulated car rental system built with plain Java 21 as a technical exercise.

## Task

Design and implement a car rental system using object-oriented principles.

**Requirements**
- Reserve a car of a given type at a desired date and time for a given number of days.
- Three car types are supported: `SEDAN`, `SUV` and `VAN`.
- The number of cars of each type is limited.
- Unit tests demonstrate that the system satisfies the requirements.

## Getting started

**Prerequisite:** Java 21. The Gradle wrapper downloads and uses the configured Gradle version, so a separate Gradle installation is not required.

Run the following from the project root:

```powershell
# Windows PowerShell
.\gradlew.bat test
.\gradlew.bat run
```

```bash
# macOS or Linux
./gradlew test
./gradlew run
```

## Usage

The application starts an interactive console. Type `help` to list commands. The fleet is initialized with 5 SEDANs, 2 SUVs and 3 VANs. Type names are case-insensitive, and rental length must be a whole number of at least one day.

Reservations must start now or in the future. Availability is checked against the full rental period, so a car can be reserved again at the exact time an earlier reservation ends.

| Command | Description |
|---|---|
| `cars` | Show the number of cars in the fleet, by type |
| `available <type> <date-time> <days>` | Show how many cars of a type are free for a period |
| `reserve <type> <date-time> <days>` | Reserve a car of the given type |
| `reservations` | List all reservations |
| `exit` or `quit` | Quit |

`<type>` is `SEDAN`, `SUV` or `VAN`. `<date-time>` uses the local date-time format `yyyy-MM-ddTHH:mm`.

Example:

```
car-rental> reserve suv 2026-12-10T10:00 3
```

Cars and reservations are held in memory and are reset when the application is restarted.
