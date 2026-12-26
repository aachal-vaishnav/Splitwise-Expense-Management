# Splitwise Expense Management

A full-stack expense-sharing app inspired by Splitwise, built with Java, Spring Boot and React.

**Live demo:** https://splitwise-expense-management.onrender.com

> Free hosting, so the first load can take about a minute. There is no login or database: every visitor sees the same data, and it resets on restart. Please use made-up details.

## Features

**In the web app**
- Create groups and add members
- Split expenses equally, by exact amount or by percentage
- Mark debts as paid and simplify group debts
- Pastel dashboard with balance bars and dark mode
- Three one-click demo groups (one per split type) and a copyable settlement summary

**In the core Java service**
- Remove members (not while they have unsettled balances)
- Individual two-person expenses and partial settlements
- Notifications on new expenses and settlements

## Tech stack

Java 17, Spring Boot (REST API), React, Vite, HTML, CSS, JUnit 5, Maven, Docker, GitHub Actions, Render

## Architecture

```
React UI  --JSON-->  ApiController  -->  Splitwise service  -->  Group (in memory)
```

## Design patterns

| Pattern   | Where |
|-----------|-------|
| Strategy  | `SplitStrategy` with `EqualSplit`, `ExactSplit`, `PercentageSplit` |
| Factory   | `SplitFactory` chooses the strategy from a `SplitType` |
| Observer  | `Group` notifies `User` members |
| Singleton | `Splitwise` |
| Facade    | `Splitwise` gives one API over users, groups and expenses |

## Engineering decisions

- **`BigDecimal` for money**, avoiding floating-point errors.
- **Paise-exact splitting:** `100.00 / 3` becomes `33.34 + 33.33 + 33.33`.
- **Validation:** exact amounts must match the total, percentages must add up to 100, and settlements cannot exceed the debt.
- **Debt simplification** matches the largest creditor with the largest debtor. It is a heuristic and does not guarantee the fewest possible payments.

## Project structure

```
frontend/                  React app
src/main/java/com/splitwise
├── api/                   REST controller
├── model/ strategy/ factory/ observer/
├── service/ exception/ util/
└── SplitwiseApplication.java
src/test/java/             JUnit 5 tests
Dockerfile
```

## Run locally

Requires JDK 17+, Maven and Node.js. Start the backend:

```bash
mvn spring-boot:run
```

In a second terminal, start the frontend and open http://localhost:5173:

```bash
cd frontend
npm install
npm run dev
```

Run the tests with `mvn test`.

## Future improvements

- Database persistence and user accounts
- Expense editing and deletion
- Multi-currency support