# Splitwise Expense Management (Core Java)

A console-based expense-sharing system inspired by Splitwise, built with core Java and object-oriented design patterns. Users can create groups, add expenses with different split rules, settle payments and simplify group debts.

> This is an in-memory console application: no database, no REST API and no authentication. It focuses on OOP design, correct money handling and testable business rules.

## Features

- Create users and groups; add/remove members (a member with unsettled balances cannot leave)
- Group expenses and individual (two-person) expenses
- Three split types: **Equal**, **Exact amount**, **Percentage**
- Settle payments (a payment can never exceed what is actually owed)
- Debt simplification to reduce the number of payments in a group
- Notifications to group members on new expenses and settlements
- Input validation with custom exceptions
- 33 JUnit 5 tests

## Design patterns

| Pattern   | Where                                                               |
|-----------|---------------------------------------------------------------------|
| Strategy  | `SplitStrategy` with `EqualSplit`, `ExactSplit`, `PercentageSplit`  |
| Factory   | `SplitFactory` chooses the strategy from a `SplitType`              |
| Observer  | `Group` notifies its `User` members through the `Observer` interface|
| Singleton | `Splitwise` (thread-safe, initialization-on-demand holder)          |
| Facade    | `Splitwise` exposes one simple API over users, groups and expenses  |

## Engineering decisions

- **`BigDecimal` for money** (always 2 decimal places) instead of `double`, so there are no floating-point errors.
- **Paise-exact splitting**: `100.00 / 3` becomes `33.34 + 33.33 + 33.33`, so shares always add up to the total.
- **Validation**: amounts must be positive with at most 2 decimals; exact amounts must sum to the total; percentages must sum to 100; no negative or duplicate values; settlements cannot exceed the outstanding debt.
- **Atomic operations**: an expense is fully validated before any balance changes.
- **Debt simplification** uses a greedy match of the largest creditor with the largest debtor. It always settles everyone correctly, but it is a heuristic: the true minimum number of transactions is NP-hard.

## Balance convention

`balances[A][B] > 0` means **B owes A**. `balances[B][A]` is always the exact negative.

## Project structure

```
src/main/java/com/splitwise
├── Main.java
├── model/      User, Group, Expense, Split, SplitType
├── strategy/   SplitStrategy, EqualSplit, ExactSplit, PercentageSplit
├── factory/    SplitFactory
├── observer/   Observer
├── service/    Splitwise (Singleton + Facade), DebtSimplifier
├── exception/  SplitwiseException and specific subclasses
└── util/       Money
src/test/java/com/splitwise   JUnit 5 tests
```

## Class diagram

```mermaid
classDiagram
    class Splitwise {
        +getInstance() Splitwise
        +createUser()
        +createGroup()
        +addExpenseToGroup()
        +addIndividualExpense()
        +settlePaymentInGroup()
        +simplifyGroupDebts()
    }
    class Group {
        +addMember()
        +removeMember()
        +addExpense()
        +settlePayment()
        +simplifyDebts()
        +notifyMembers()
    }
    class User
    class Expense
    class Split
    class Observer {
        <<interface>>
        +update(message)
    }
    class SplitStrategy {
        <<interface>>
        +calculateSplit()
    }
    class EqualSplit
    class ExactSplit
    class PercentageSplit
    class SplitFactory
    class DebtSimplifier

    Splitwise --> Group
    Splitwise --> User
    Group o-- User : members
    Group --> Expense
    Expense --> Split
    User ..|> Observer
    EqualSplit ..|> SplitStrategy
    ExactSplit ..|> SplitStrategy
    PercentageSplit ..|> SplitStrategy
    SplitFactory ..> SplitStrategy
    Group ..> SplitFactory
    Group ..> DebtSimplifier
```

## How to run

Requires JDK 17+.

**With Maven**
```bash
mvn test                       # run the tests
mvn compile exec:java -Dexec.mainClass=com.splitwise.Main
```

**Without Maven**
```bash
mkdir -p out && javac -d out $(find src/main -name '*.java')
java -cp out com.splitwise.Main
```

## Sample output (excerpt)

```
=========== Group Balances ====================
Aditya's balances in group:
  Rohit owes Aditya: Rs 200.00
  Saurav owes Aditya: Rs 200.00
Manish's balances in group:
  Saurav owes Manish: Rs 200.00
...
Debts have been simplified for group: Hostel Expenses

Aditya's balances in group:
  Saurav owes Aditya: Rs 400.00
Manish's balances in group:
  Rohit owes Manish: Rs 200.00

=========== Invalid input is rejected ====================
REJECTED (Percentages add up to 90): Percentages must add up to 100 but add up to 90.00
REJECTED (Saurav tries to pay Aditya more than he owes): Saurav owes Aditya only Rs 400.00, cannot settle Rs 500.00

Individual expense added: Coffee (Rs 40.00) paid by Rohit, Saurav's share: Rs 20.00
```

## Possible future improvements

- Persistence (database) and a REST API layer
- Exact minimum-transaction debt simplification
- Expense history, edit/delete, and multi-currency support
