# Squad Manager API

A REST API built with Spring Boot 4 to manage football teams, players, matches, and match sheets.

This project is the backend rewrite of [gestion-equipe-foot](https://github.com/leul-mulugeta/gestion-equipe-foot),
transitioning from a PHP prototype to an API supporting multiple teams with isolated data.

## Features

- **Authentication & Roles**: JWT-based authentication with role-based access control.
- **Data Isolation**: Coaches manage strictly their own team and matches; moderators have global access.
- **Squad & Player Management**: Track players, positions, and active statuses.
- **Match Sheets**: Roster selection and lineup validation rules (starters, substitutes, minimum player requirements).
- **Public Endpoints**: Open access for match schedules and results.

## Tech Stack

- **Language**: Java 21
- **Framework**: Spring Boot 4.1.1
- **Database**: MySQL
- **Containerization**: Docker Compose
- **Build Tool**: Maven Wrapper
- **Testing**: JUnit Jupiter, Mockito, AssertJ, Spring MockMvc, and Testcontainers

## Getting Started

### Prerequisites

- JDK 21+
- A running MySQL database, either:
    - **Docker** (recommended: Spring Boot starts the database automatically via Docker Compose)
    - **A standalone MySQL server**

### Run Locally

1. Clone the repository:

```powershell
git clone https://github.com/leul-mulugeta/squad-manager-api.git
cd squad-manager-api
```

2. Create your `.env` configuration file:

```powershell
cp .env.example .env
```

- **With Docker (recommended)**: Default values work out of the box (`DOCKER_ENABLED=true`).
- **With standalone MySQL**: Set `DOCKER_ENABLED=false` and adjust credentials (`DB_HOST`, `DB_PORT`, etc.) if needed.

3. Start the application (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

*(You can also simply run the application using your IDE's Run button).*

The application runs by default on `http://localhost:8080`.

4. Test the verification endpoint:

```powershell
curl http://localhost:8080/bonjour
# Output: Bonjour le monde !
```

## API Documentation

Once the application is running, interactive API documentation is available
through [Swagger UI](http://localhost:8080/swagger-ui.html).

## Tests

Run the full test suite:

```powershell
.\mvnw.cmd test
```

Docker must be running to execute the full test suite. Testcontainers automatically manages a temporary MySQL database,
separate from the development database.

To run specific test classes, list their names without the `.java` extension, separated by commas:

```powershell
.\mvnw.cmd "-Dtest=FirstTestClass,SecondTestClass" test
```

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
