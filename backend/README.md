# Pigit Farm Management - Backend

Backend service for the **Pigit** farm management and food retail platform, built with **Java 21** and **Spring Boot 3.5.16**.

---

## 1. Prerequisites

* **Java Development Kit (JDK)**: Version **21** (compatible with Oracle JDK / OpenJDK 21).
* **Database**: **MySQL Server 8.0.16+** (requires support for `CHECK` constraints and `utf8mb4`).
* **Build Tool**: **Apache Maven 3.9+** (or use the included Maven Wrapper / IDE).

---

## 2. Environment Setup Guide

### Step 1: MySQL Database Setup

1. Start your local or remote MySQL Server.
2. Create the `pigit` database (if it does not exist):

   ```sql
   CREATE DATABASE IF NOT EXISTS pigit
     CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
   ```

3. Import the schema file located in the project's `database/` directory:
   * File path: `database/Pigit_database_schema_v1.sql`
   * You can execute this file using **MySQL Workbench**, **DBeaver**, or the MySQL CLI:

     ```bash
     mysql -u root -p pigit < ../database/Pigit_database_schema_v1.sql
     ```

### Step 2: Maven Installation & Setup

Choose one of the following methods:

* **Method A - Automatic Install via Winget (Recommended for Windows):**
  Open PowerShell and run:
  
  ```powershell
  winget install Apache.Maven
  ```

  Restart PowerShell and verify with `mvn -v`.

* **Method B - Manual Installation from Apache:**
  1. Download `apache-maven-3.9.9-bin.zip` from [https://maven.apache.org/download.cgi](https://maven.apache.org/download.cgi).
  2. Extract the archive to `C:\Program Files\apache-maven-3.9.9`.
  3. Add `C:\Program Files\apache-maven-3.9.9\bin` to your system **Path** environment variable.
  4. Ensure your **`JAVA_HOME`** variable points to your JDK directory (e.g., `C:\Program Files\Java\jdk-21`).
  5. Open a new terminal and verify with `mvn -v`.

* **Method C - Using Maven Wrapper:**
  Execute the wrapper script located in the `backend/` directory:

  ```powershell
  .\mvnw spring-boot:run
  ```

* **Method D - Using an IDE:**
  * **VS Code**: Install *Extension Pack for Java* and *Spring Boot Tools*, open `FarmApplication.java`, and click **Run** above the `main` method.
  * **IntelliJ IDEA**: Open the `backend` folder in IntelliJ, wait for Maven dependencies to sync, and click the green **Run ▶** button.

---

## 3. Application Configuration (`application.yml`)

The primary configuration file is located at `src/main/resources/application.yml`.

Supported environment variables and their default values:

| Environment Variable | Description | Default Value |
| :--- | :--- | :--- |
| `PORT` | HTTP Server Port | `8080` |
| `DB_HOST` | MySQL Host | `localhost` |
| `DB_PORT` | MySQL Port | `3306` |
| `DB_NAME` | Database Name | `pigit` |
| `DB_USERNAME` | Database Username | `root` |
| `DB_PASSWORD` | Database Password | *(empty)* |
| `JWT_SECRET` | Secret Key for JWT Signing | *(pre-configured)* |
| `JWT_EXPIRATION_MS` | Access Token Expiration | `86400000` (24 hours) |
| `JWT_REFRESH_EXPIRATION_MS` | Refresh Token Expiration | `604800000` (7 days) |

> **Timezone Notice**: The database schema strictly requires all `DATETIME` timestamps to be stored in **UTC**. Both the JDBC connection string and Spring Data JPA / Hibernate have been pre-configured to UTC.

---

## 4. Project Structure

```text
backend/src/main/java/com/farm/management/
├── config/             # Security, CORS, Swagger OpenAPI, and JPA Auditing configurations
├── controller/         # REST Controllers handling incoming HTTP requests
├── dto/
│   ├── request/        # Request payload Data Transfer Objects
│   └── response/       # Standardized response format (ApiResponse<T>, AuthResponse)
├── entity/             # JPA Entities mapped to MySQL database tables (User, Role, ...)
├── exception/          # Centralized global exception handling (GlobalExceptionHandler)
├── repository/         # Spring Data JPA Repositories
├── security/           # JWT Token Provider, authentication filters, and UserDetails
├── service/            # Business logic service interfaces
│   └── impl/           # Business logic service implementations
└── FarmApplication.java # Spring Boot main entry point
```
