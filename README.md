# 💸 FinPulse — Smart Personal Budget & Subscription Leak Detector

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.9-C71A36?logo=apachemaven&logoColor=white)
![H2](https://img.shields.io/badge/Database-H2%20in--memory-4479A1)
![Tests](https://img.shields.io/badge/tests-11%20passing-brightgreen)
![License](https://img.shields.io/badge/license-MIT-blue)
![PRs Welcome](https://img.shields.io/badge/PRs-welcome-ff69b4)

> A full-stack Spring Boot web app that scores your monthly financial health, warns when a
> spending category is burning through its budget too fast, and hunts down the subscriptions
> quietly draining your bank account.

FinPulse is a single-server, full-stack Spring Boot web app whose REST API **and** responsive
web dashboard are both served from **`http://localhost:8080`** — no separate frontend build,
no external services, no configuration. Clone it, run it, and a realistic demo dashboard
appears instantly.

It ships with **three financial analysis engines** written in plain Java:

1. 🩺 **Budget Health Score** — a 0–100 score with `EXCELLENT / HEALTHY / AT_RISK / CRITICAL` grades.
2. 🚀 **Spending Velocity & Safe Daily Limit** — detects categories outpacing the month and computes a safe daily allowance.
3. 🕵️ **Subscription Leak & Renewal Detector** — flags duplicate-category leaks, high income burden, and renewals due within 7 days.

### ✨ Highlights

- Clean **3-tier Spring Boot** architecture (`controller → service → repository`) with DTO records, bean validation and global exception handling
- **Zero-setup** — in-memory H2 database, auto-seeded with realistic Indian young-professional data on start
- **Modern dashboard** — Tailwind CSS + Chart.js, live chart refresh on every CRUD action (no page reload)
- **Tested** — JUnit 5 + Mockito suite covers all three engines and the full dashboard pipeline
- **Deterministic** — a injected `Clock` bean makes every date/velocity calculation testable

---

## 📑 Table of Contents

- [Repository Map](#repository-map)
- [Tech Stack](#1-tech-stack)
- [Architecture](#2-architecture-clean-3-tier)
- [The Three Analysis Engines](#3-the-three-analysis-engines)
- [REST API](#4-rest-api)
- [Seed Data](#5-seed-data)
- [Frontend Dashboard](#6-frontend-dashboard)
- [Setup & Run](#7-setup--run)
- [Project Layout](#8-project-layout)
- [License](#9-license)

---

## Repository Map

Every source file, grouped so a reviewer can jump straight to what matters. Links are
relative to this file — click any of them to open it on GitHub.

**🚀 Entry point & configuration**

| File | Purpose |
|------|---------|
| [BudgetApplication.java](src/finpulse/BudgetApplication.java) | `@SpringBootApplication` entry point |
| [config/AppConfig.java](src/finpulse/config/AppConfig.java) | `Clock` bean — deterministic dates |
| [config/DataSeeder.java](src/finpulse/config/DataSeeder.java) | Demo-data `CommandLineRunner` |
| [application.properties](resources/application.properties) | Port · H2 · JPA · H2 console |

**🌐 Controllers — the REST API**

| File | Endpoints |
|------|-----------|
| [AnalyticsController.java](src/finpulse/controller/AnalyticsController.java) | `GET /api/analytics/dashboard` |
| [BudgetController.java](src/finpulse/controller/BudgetController.java) | `GET` · `PUT /api/budget` |
| [ExpenseController.java](src/finpulse/controller/ExpenseController.java) | `GET` · `POST` · `DELETE /api/expenses` |
| [SubscriptionController.java](src/finpulse/controller/SubscriptionController.java) | `GET` · `POST` · `PATCH` · `DELETE /api/subscriptions` |

**🧠 Services — business logic (⭐ start with AnalyticsService)**

| File | Purpose |
|------|---------|
| [service/AnalyticsService.java](src/finpulse/service/AnalyticsService.java) | ⭐ The **3 engines**: health score · velocity · leaks |
| [service/BudgetService.java](src/finpulse/service/BudgetService.java) | Budget + category-limit CRUD |
| [service/ExpenseService.java](src/finpulse/service/ExpenseService.java) | Expense CRUD |
| [service/SubscriptionService.java](src/finpulse/service/SubscriptionService.java) | Subscription CRUD + pause/resume |
| [service/Months.java](src/finpulse/service/Months.java) | `yyyy-MM` / date parsing |

**🧱 Domain & data access**

| Folder | Contents |
|--------|----------|
| [model/](src/finpulse/model) | Entities + enums (`MonthlyBudget`, `CategoryLimit`, `Expense`, `Subscription`) |
| [repository/](src/finpulse/repository) | 4 Spring Data JPA interfaces |
| [dto/](src/finpulse/dto) | 17 request/response records |
| [exception/](src/finpulse/exception) | Global handler + custom exceptions |

**🖥️ Frontend (served at `/`)**

| File | Purpose |
|------|---------|
| [index.html](resources/static/index.html) | Dashboard markup |
| [styles.css](resources/static/styles.css) | Tailwind + custom theme |
| [app.js](resources/static/app.js) | Client logic + Chart.js rendering |

**✅ Tests**

| File | Covers |
|------|--------|
| [AnalyticsServiceTest.java](test/finpulse/service/AnalyticsServiceTest.java) | Velocity · grades · month math · dashboard pipeline (11 tests) |

---

## 1. Tech Stack

| Layer      | Technology                                                             |
|------------|------------------------------------------------------------------------|
| Language   | Java 17                                                                |
| Framework  | Spring Boot **4.2.0** (Web, Data JPA, Validation)                      |
| Database   | H2 in-memory (`jdbc:h2:mem:budgetdb`) — zero setup, reseeded on start   |
| ORM        | Hibernate ORM 7 / JPA                                                  |
| Build      | Maven (Spring Boot parent BOM manages all versions)                    |
| Utilities  | Lombok                                                                 |
| Testing    | JUnit 5 + Mockito (`spring-boot-starter-test`)                         |
| Frontend   | HTML5, Tailwind CSS (CDN), Chart.js 4 (CDN), Vanilla JS (`fetch`)      |

All amounts are rendered in Indian Rupees (₹) via `Intl.NumberFormat('en-IN')`.

---

## 2. Architecture (Clean 3-tier)

```
Browser (index.html + app.js + styles.css)
        │  fetch()  JSON
        ▼
┌──────────────────────────────────────────────────────────┐
│ controller/   AnalyticsController · BudgetController      │
│               ExpenseController  · SubscriptionController │
├──────────────────────────────────────────────────────────┤
│ service/      AnalyticsService  ← THE 3 ENGINES           │
│               BudgetService · ExpenseService              │
│               SubscriptionService · Months (date parsing) │
├──────────────────────────────────────────────────────────┤
│ repository/   Spring Data JPA repositories                │
│ model/        JPA entities + enums                        │
│ dto/          Java records (request/response contracts)   │
│ exception/    GlobalExceptionHandler + custom exceptions  │
│ config/       AppConfig (Clock bean) · DataSeeder         │
└──────────────────────────────────────────────────────────┘
        ▼
   H2 in-memory DB (create-drop per run)
```

**Package root:** `finpulse`

- **controller** — thin HTTP layer, `@Valid` bean validation, correct status codes.
- **service** — all business logic; `AnalyticsService` holds the three engines.
- **repository** — interface-only Spring Data JPA access.
- **model** — `MonthlyBudget`, `CategoryLimit`, `Expense`, `Subscription` + enums.
- **dto** — immutable records forming the API contract.
- **exception** — `ResourceNotFoundException`, `BadRequestException`, and a
  `@RestControllerAdvice` that maps errors to a consistent `ApiError` payload.
- **config** — a `Clock` bean (injected everywhere, so date logic is deterministic and
  testable) and `DataSeeder` (a `CommandLineRunner`).

### Data model

| Entity          | Key fields                                                                                       |
|-----------------|--------------------------------------------------------------------------------------------------|
| `MonthlyBudget` | `monthYear` (`yyyy-MM`), `monthlyIncome`, `savingsTargetPercent` (default **20.0**)             |
| `CategoryLimit` | `monthYear`, `category` (FOOD/RENT/TRAVEL/SHOPPING/ENTERTAINMENT/UTILITIES/HEALTH/OTHER), `allocatedAmount` |
| `Expense`       | `title`, `amount`, `category`, `expenseDate`, `notes`                                            |
| `Subscription`  | `name`, `category` (STREAMING/MUSIC/CLOUD/FITNESS/SOFTWARE/OTHER), `amount`, `billingCycle` (MONTHLY/YEARLY), `nextRenewalDate`, `active` |

Enums expose a case-insensitive `from(String)` parser, so `"food"` and `"FOOD"` both work.

---

## 3. The Three Analysis Engines

All three live in [`AnalyticsService`](src/finpulse/service/AnalyticsService.java)
and are exposed together by `GET /api/analytics/dashboard`.

### 3.1 Budget Health Score (0–100)

Start at **100** and subtract three capped penalties:

```
Deductions
├─ Savings shortfall ........ up to 35   →  shortfallRatio * 35
│        where shortfallRatio = (target − actualSavingsRate) / target
│        (only when actual savings rate < target; 0 otherwise)
├─ Category breaches ....... up to 35   →  OVERSPENT * 10  +  HIGH_VELOCITY * 5
└─ Subscription leaks ...... up to 30   →  leaks * 10

score = round( clamp(100 − totalDeduction, 0, 100) )
```

Savings rate = `(income − totalExpenses) / income * 100`, where
`totalExpenses = one-off expenses + normalised monthly subscription cost`.

**Grades:**

| Score   | Grade       |
|---------|-------------|
| 80–100  | `EXCELLENT` |
| 60–79   | `HEALTHY`   |
| 40–59   | `AT_RISK`   |
| 0–39    | `CRITICAL`  |

### 3.2 Spending Velocity & Safe Daily Limit

Compares how much of a category budget is **spent** against how much of the **month has
elapsed**:

```
spentPercent = spent / allocated * 100
elapsedPercent =
    past month   → 100%
    future month → 0%
    day 1        → 50%   (avoids a near-zero baseline)
    otherwise    → dayOfMonth / daysInMonth * 100

status =
    OVERSPENT        if spentPercent >= 100
    HIGH_VELOCITY    if spentPercent > elapsedPercent + 15
    ON_TRACK         otherwise
```

**Safe daily spend** = `max(0, remainingBudget / daysRemaining)`, where the divisor is the
**inclusive** count of days left in the current month (`daysInMonth − day + 1`, today
counts) or the full month length for any other month.

### 3.3 Subscription Leak & Renewal Detector

```
Normalisation : monthlyCost = YEARLY ? amount / 12 : amount

Leaks (SubscriptionLeak):
  • DUPLICATE_CATEGORY — 2+ active subscriptions in the same category
                         (impact = combined monthly cost)
  • HIGH_BURDEN        — total subscription cost > 15% of monthly income

Renewals (UpcomingRenewal):
  • any active subscription whose nextRenewalDate is 0–7 days from today,
    sorted ascending by days remaining
```

---

## 4. REST API

Base URL: `http://localhost:8080` · All responses are JSON.

| Method   | Endpoint                                  | Description                                            |
|----------|-------------------------------------------|--------------------------------------------------------|
| `GET`    | `/api/analytics/dashboard?month=YYYY-MM`  | Full dashboard payload (KPIs, score, alerts, leaks)    |
| `GET`    | `/api/budget?month=YYYY-MM`               | Budget + category limits for a month                   |
| `PUT`    | `/api/budget`                             | Create/update budget & limits (upsert)                 |
| `GET`    | `/api/expenses?month=YYYY-MM`             | List expenses for a month (newest first)               |
| `POST`   | `/api/expenses`                           | Add an expense → `201 Created`                          |
| `DELETE` | `/api/expenses/{id}`                      | Delete an expense → `204 No Content`                    |
| `GET`    | `/api/subscriptions`                      | List all subscriptions (active first)                  |
| `POST`   | `/api/subscriptions`                      | Add a subscription → `201 Created`                      |
| `PATCH`  | `/api/subscriptions/{id}/toggle`          | Pause / resume a subscription                          |
| `DELETE` | `/api/subscriptions/{id}`                 | Delete a subscription → `204 No Content`               |

`month` defaults to the **current** month when omitted on the dashboard endpoint.

### Example request bodies

**POST `/api/expenses`**

```json
{
  "title": "Team lunch",
  "amount": 850.0,
  "category": "FOOD",
  "expenseDate": "2026-12-14",
  "notes": "optional"
}
```

**POST `/api/subscriptions`**

```json
{
  "name": "YouTube Premium",
  "category": "STREAMING",
  "amount": 149.0,
  "billingCycle": "MONTHLY",
  "nextRenewalDate": "2026-12-20",
  "active": true
}
```

**PUT `/api/budget`**

```json
{
  "monthYear": "2026-12",
  "monthlyIncome": 65000.0,
  "savingsTargetPercent": 20.0,
  "categoryLimits": [
    { "category": "FOOD",   "allocatedAmount": 10000.0 },
    { "category": "RENT",   "allocatedAmount": 18000.0 }
  ]
}
```

### Errors

Validation failures and unknown enum values return **HTTP 400**, missing resources
**HTTP 404**, both with a consistent body:

```json
{ "timestamp": "...", "status": 400, "error": "Bad Request",
  "message": "...", "path": "/api/expenses" }
```

---

## 5. Seed Data

The H2 database starts empty and `DataSeeder` populates the **current month** on every
fresh boot (it skips if data already exists). It is deliberately tuned so all three
engines light up:

- Income **₹65,000**, savings target **20%**
- 7 category limits (FOOD ₹10k, RENT ₹18k, TRAVEL ₹8k, SHOPPING ₹8k, ENTERTAINMENT ₹5k, UTILITIES ₹5k, HEALTH ₹2k)
- 12 realistic expenses — FOOD trips **HIGH_VELOCITY**, RENT is fully **OVERSPENT**
- 5 subscriptions — **Netflix ₹649 + Prime Video ₹299** form a duplicate-STREAMING leak;
  **Cult.fit ₹1,499** nudges the subscription load over 15% of income; **Netflix (3 days)**
  and **Google One (6 days)** appear in upcoming renewals

That yields a demo **health score of 75 (HEALTHY)**.

---

## 6. Frontend Dashboard

Served from `resources/static/`:

- **Top bar** — month selector (defaults to current month), *Add Expense*, *Add Subscription*, *Edit Budget*
- **Hero row** — semicircular Chart.js gauge for the health score + 4 KPI cards
  (income, total spend, remaining, safe daily spend)
- **Middle row** — bar chart (budget vs. spent per category), doughnut chart (spend
  breakdown), smart alerts panel, upcoming renewals list
- **Bottom row** — expenses table with category filter, subscription tracker with an
  active/paused toggle
- All CRUD actions call the API via `fetch()` and **live-refresh every chart without a
  page reload**; toast notifications confirm each action.

---

## 7. Setup & Run

### Prerequisites

- **JDK 17+** (`java -version` should report 17 or newer)
- **Maven 3.9+** (or use the Maven wrapper if present)

If multiple JDKs are installed, point Maven at 17 first, e.g. on Windows PowerShell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.16.8-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

### Build & test

```bash
mvn clean test
```

Runs the JUnit 5 + Mockito suite for `AnalyticsService` (velocity classification, grades,
month/divisor math, and the full dashboard pipeline including leak & renewal detection).

### Run the app

```bash
mvn spring-boot:run
```

Then open **http://localhost:8080** in your browser.

> The app uses port **8080**. If it is already occupied, free it or change
> `server.port` in `resources/application.properties`.

### Package as a runnable JAR

```bash
mvn clean package
java -jar target/budget-leak-detector-1.0.0.jar
```

### H2 console (optional)

Browse the live database at **http://localhost:8080/h2-console**

```
JDBC URL : jdbc:h2:mem:budgetdb
User     : sa
Password : (empty)
```

---

## 8. Project Layout

```
finpulse-budget-tracker/
├── pom.xml
├── README.md
├── LICENSE
├── .gitignore
├── src/                      ← Java sources (package root: finpulse)
│   └── finpulse/
│       ├── BudgetApplication.java
│       ├── config/           AppConfig · DataSeeder
│       ├── controller/       Analytics · Budget · Expense · Subscription
│       ├── dto/              request/response records
│       ├── exception/        handlers + custom exceptions
│       ├── model/            entities + enums
│       ├── repository/       Spring Data JPA interfaces
│       └── service/          AnalyticsService (3 engines) + CRUD services
├── resources/                ← classpath resources
│   ├── application.properties
│   └── static/               index.html · styles.css · app.js
└── test/                     ← Java test sources
    └── finpulse/
        └── service/
            └── AnalyticsServiceTest.java
```

> **Flat layout.** This project uses a flattened Maven directory layout so the files are only
> a couple of clicks deep: Java sources under [`src/`](src), classpath resources under
> [`resources/`](resources), tests under [`test/`](test). This is wired up in
> [pom.xml](pom.xml) via `<sourceDirectory>`, `<testSourceDirectory>` and `<resources>`, and
> it builds and runs exactly like a standard Maven project (`mvn test`, `mvn spring-boot:run`).

---

## 9. License

Released under the [MIT License](LICENSE).

---

<p align="center">Built with ☕ Java and a healthy respect for your savings rate.</p>

