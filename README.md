# Employee Management System (EMS)

A full-stack **Employee Management System** built using technologies aligned with my developer profile: **Java 21**, a zero-dependency **REST API** (`com.sun.net.httpserver.HttpServer`), **OOP & Collections Framework** (`LinkedHashMap` / `ArrayList`), **Custom Exception Handling**, **File Handling (JSON persistence)**, and a responsive **HTML5 / CSS3 / JavaScript (ES6+)** frontend using the **Fetch API** and **`async/await`**.

This project also demonstrates an organized **Git & GitHub workflow** featuring `.gitignore` hygiene, separate feature branches, meaningful commits, merge history, and Pull Request collaboration.

---

## Features

- **Employee Registration (`POST /api/employees`)**: Registers new employees with automatic sequential ID generation (`EMP-1001`, `EMP-1002`, ...), field validation, and duplicate-email protection.
- **Employee Listing, Search & Filtering (`GET /api/employees`)**: Supports live text search (ID, name, email, role, department, location), department filter, status filter (`Active`, `On Leave`, `Inactive`), and multi-column sorting.
- **Dashboard Summary Statistics (`GET /api/employees/stats`)**: Tracks total employees, active staff, employees on leave/inactive, department count, average salary, and annual payroll.
- **Update Employee Details (`PUT /api/employees/{id}`)**: Edits existing employee records while enforcing unique email rules and data validation.
- **Delete Employee Records (`DELETE /api/employees/{id}`)**: Safely removes records through a confirmation modal.
- **Persistent File Storage**: Stores data in `data/employees.json` (git-ignored) and initializes automatically from tracked `data/employees.seed.json`.
- **Responsive Web Dashboard**: Clean desktop and mobile layout with KPI cards, modals, inline validation messages, and toast notifications.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Backend Language | Java 21 (OOP, Interfaces, Collections Framework, Custom Exceptions) |
| REST Server | Built-in `com.sun.net.httpserver.HttpServer` (zero external dependencies) |
| Persistence | Atomic JSON file storage (`java.nio.file`) with `LinkedHashMap` & `ArrayList` |
| Frontend | HTML5, CSS3 (Grid/Flexbox, responsive media queries), JavaScript (ES6+, Fetch API, `async/await`) |
| Version Control | Git & GitHub (feature branches, Pull Requests, `.gitignore`) |

---

## Project Structure

```text
Git-Based Employee Management System/
├── .gitignore
├── README.md
├── build.ps1
├── run.ps1
├── data/
│   └── employees.seed.json      # Tracked sample dataset copied on first run
├── docs/
│   ├── PROJECT_SUMMARY.md       # Summary of Git & GitHub workflow usage
│   └── screenshots/             # Git commands, branches, commits & UI captures
├── src/
│   └── com/ems/
│       ├── App.java             # Application entry point
│       ├── model/
│       │   └── Employee.java
│       ├── exception/
│       │   ├── DuplicateEmailException.java
│       │   ├── EmployeeNotFoundException.java
│       │   └── InvalidEmployeeDataException.java
│       ├── repository/
│       │   ├── EmployeeRepository.java
│       │   └── FileEmployeeRepository.java
│       ├── service/
│       │   └── EmployeeService.java
│       ├── util/
│       │   └── JsonUtil.java
│       └── web/
│           └── EmployeeHttpServer.java
├── test/
│   └── com/ems/
│       └── EmployeeServiceTest.java
└── web/
    ├── index.html
    ├── styles.css
    └── app.js
```

---

## Setup & Running Locally

### Prerequisites
- **Java JDK 21** (no Maven or Gradle installation required)
- **PowerShell** (Windows) or any terminal with `javac` / `java`
- **Git**

### 1. Clone the Repository
```bash
git clone https://github.com/LIKITH-AFK/git-based-employee-management-system.git
cd git-based-employee-management-system
```

### 2. Build and Run (Windows PowerShell)
```powershell
.\build.ps1
.\run.ps1
```

Then open **http://localhost:8080** in your browser.

To run on a custom port:
```powershell
.\run.ps1 -Port 9090
```

### 3. Build and Run (Cross-platform `javac`/`java`)
```bash
mkdir -p out
javac --release 21 -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out com.ems.App --port 8080
```

### 4. Run Automated Tests
```powershell
.\build.ps1 -IncludeTests
& "C:\Program Files\Java\latest\jdk-21\bin\java.exe" -cp out com.ems.EmployeeServiceTest
```

---

## REST API Endpoints

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/health` | Health check status |
| `GET` | `/api/employees` | List employees (`search`, `department`, `status`, `sortBy`, `sortDir`) |
| `GET` | `/api/employees/stats` | Summary KPIs and department breakdown |
| `GET` | `/api/employees/{id}` | Retrieve a single employee record |
| `POST` | `/api/employees` | Register a new employee |
| `PUT` | `/api/employees/{id}` | Update an existing employee |
| `DELETE` | `/api/employees/{id}` | Delete an employee record |

---

## Git Workflow & Branching Strategy

All features were developed on dedicated branches and integrated into `main` using descriptive commits and `--no-ff` merge commits so the development graph remains transparent:

| Branch | Purpose |
| --- | --- |
| `main` | Stable production-ready branch |
| `feature/employee-model-storage` | `Employee` model, custom exceptions, `JsonUtil`, `EmployeeRepository`, `FileEmployeeRepository` |
| `feature/employee-registration` | `EmployeeService` registration logic, validation rules, duplicate email guard |
| `feature/employee-listing` | Listing, search, department/status filtering, sorting, and stats |
| `feature/employee-update-delete` | Update/delete service methods, `EmployeeHttpServer`, `App` entry point |
| `feature/web-ui` | Responsive HTML5/CSS3/JS dashboard, CRUD modals, toast notifications |
| `feature/tests-and-docs` | Automated verification suite, `README.md`, `docs/PROJECT_SUMMARY.md` |
| `feature/export-csv` | Enhancement branch adding CSV export — merged via [Pull Request #1](https://github.com/LIKITH-AFK/git-based-employee-management-system/pull/1) (`c19308d`) |

Check the commit graph locally with:
```bash
git log --graph --oneline --decorate --all
```

---

## Screenshots

### Web Dashboard
![Employee Management System Dashboard](docs/screenshots/04-web-dashboard.png)

### Git Branches, Status & `.gitignore` Verification
![Git Branches and Status](docs/screenshots/01-git-branches-and-status.png)

### Git Commit History & Feature Branch Merges
![Git Commit History](docs/screenshots/02-git-commit-history.png)

### GitHub Repository Home
![GitHub Repository Home](docs/screenshots/06-github-repo-home.png)

### Merged Pull Request (#1)
![GitHub Merged Pull Request](docs/screenshots/05-github-merged-pr.png)

### GitHub Branches
![GitHub Branches](docs/screenshots/07-github-branches.png)

### JDK 21 Build & Automated Test Suite
![Build and Tests](docs/screenshots/03-build-and-tests.png)

---

## Author

**Likith Sai Ram Guri**
- GitHub: [https://github.com/LIKITH-AFK](https://github.com/LIKITH-AFK)
- LinkedIn: [https://www.linkedin.com/in/gurilikithsairam/](https://www.linkedin.com/in/gurilikithsairam/)
- Email: `likithsairam15@gmail.com`
