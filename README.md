# EcoBite: Community Food Rescue

EcoBite is a native Android app (Kotlin) that connects **food donors** (cafés, bakeries, grocers, warungs) with **recipients** (individuals and charities) and **volunteer collectors** in the Klang Valley. It covers the full journey of surplus food: listing, reservation, pickup and tracking.

Built for SWC3403/SWC3713 Mobile Application Development, Session 0826.

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white) ![Android](https://img.shields.io/badge/Android%207.0%2B-3DDC84?logo=android&logoColor=white) ![SQLite](https://img.shields.io/badge/SQLite-003B57?logo=sqlite&logoColor=white) ![Material 3](https://img.shields.io/badge/Material%20Design%203-757575?logo=materialdesign&logoColor=white)

## Screenshots

| Explore (Recipient) | Reserve dialog | List Surplus (Donor) | Rescue Ops (Volunteer) | History & Impact |
|---|---|---|---|---|
| <img src="docs/screenshots/explore.jpg" width="160"> | <img src="docs/screenshots/reserve.jpg" width="160"> | <img src="docs/screenshots/list-surplus.jpg" width="160"> | <img src="docs/screenshots/rescue-ops.jpg" width="160"> | <img src="docs/screenshots/history.jpg" width="160"> |

## Why

Malaysians throw away thousands of tonnes of edible food every day, much of it surplus from cafés, bakeries and grocers that is still safe at closing time. Small donors have no simple way to announce a few leftover bags, and people who need food have no reliable way to see what is available nearby. EcoBite gives all three groups one app.

## Team

A group project by three students. My part is marked.

| Member | Responsibilities |
|---|---|
| **Sairul Ali bin Saiful** (me) | Requirements and problem analysis; database design (ERD, SQLite helper, transactions); Rescue Ops and History screens; unit testing |
| Luqman Hakeem Syah bin Mohamad Nazrin | Interface design (wireframes, final screens, illustrations); Explore screen, search/filter and reservation dialog; accessibility |
| Muhammad Fauzan bin Dwi Indratno | List Surplus screen, photo storage and validation; functional testing; user manual and report |

**Testing:** 20 JUnit unit tests (all passing) and 10 functional test cases on the Android emulator (all passing).

## Features

| # | Required feature | Where | What it does |
|---|---|---|---|
| 1 | Surplus-food listing | **List Surplus** tab (Donor) | Donor lists food with an optional photo, price (or free), quantity and a pickup window |
| 2 | Search / filter | **Explore** tab (Recipient) | Keyword search (title, donor, description), category chips, collection-area filter |
| 3 | Reservation | Explore → **Reserve** | Choose a quantity, enter name and phone, get a unique code (e.g. `EB-4821`). Stock is reduced in the same database transaction |
| 4 | Pickup scheduling | Reserve dialog | Time picker. The chosen time must fall inside the donor's collection window |
| 5 | Collection-status update | **Rescue Ops** tab (Volunteer) | `Start Transit` → `Complete Handover` (the volunteer must enter the recipient's code) or `Cancel` (bags go back to stock). Every change is logged to a timeline |
| 6 | Donation / collection history | **History** tab | *Collections*: reservations filtered by status; tap one to see its tracking timeline. *Donations*: each listing with bags collected and pending. Impact totals at the top |

Other details:
- **Role switcher** in the top bar to jump between Recipient, Donor and Volunteer during a demo.
- **Validation** with field-level error messages for phone format, prices, quantity and time windows, plus a scroll to the first error.
- **Accessibility**: content descriptions on meaningful images, screen-reader summaries on cards, decorative icons hidden from screen readers, and 48dp touch targets on small controls.
- **Graphics**: a food illustration for each category (vector, crisp at any size), or the donor's own photo.

## How to run

1. Open the project in **Android Studio** and let Gradle sync.
2. Run the `app` configuration on an emulator or a phone (Android 7.0 / API 24 or later).
3. The database is created with sample data on first launch: 6 listings and 6 reservations covering every status.

> **Updating from the earlier version?** The database version went from 1 to 2. On first launch the old tables are dropped and rebuilt with fresh sample data. To reset the demo data at any time, go to **Settings → Apps → EcoBite → Storage → Clear storage**.

Run the unit tests with `./gradlew test`, or right-click `app/src/test` → *Run Tests*.

## Data & storage

All data is stored **internally on the device**:

| What | Where | Why |
|---|---|---|
| Food, donors, recipients, reservations, status history | **SQLite** (`ecobite_rescue.db`) via `SQLiteOpenHelper` | Structured, relational data that needs filtering, joins and transactions |
| Food photos | **Internal storage** `files/food_photos/*.jpg` (path saved in SQLite) | Images are too large for the database. Internal storage is private to the app |
| Last recipient / volunteer name | **SharedPreferences** (`ecobite_prefs`) | Small key-value convenience data so users don't retype their details |

### ERD

```mermaid
erDiagram
    DONORS ||--o{ FOOD_ITEMS : lists
    FOOD_ITEMS ||--o{ RESERVATIONS : "reserved through"
    RECIPIENTS ||--o{ RESERVATIONS : makes
    RESERVATIONS ||--|{ STATUS_UPDATES : "tracked by"

    DONORS {
        int id PK
        text name
        text contact
        int created_at
    }
    RECIPIENTS {
        int id PK
        text name
        text phone UK
        int created_at
    }
    FOOD_ITEMS {
        int id PK
        int donor_id FK
        text title
        text category
        text collection_area
        text address
        real original_price
        real discounted_price
        int quantity_available
        int quantity_total
        text pickup_start_time
        text pickup_end_time
        text pickup_date
        text description
        text dietary_tag
        text image_path
        text status
        int created_at
    }
    RESERVATIONS {
        int id PK
        text reservation_code UK
        int food_id FK
        int recipient_id FK
        int quantity
        real total_amount
        text scheduled_pickup_time
        text status
        text volunteer_collector
        int created_at
        int collected_at
    }
    STATUS_UPDATES {
        int id PK
        int reservation_id FK
        text status
        text updated_by
        text note
        int updated_at
    }
```

Integrity rules enforced by SQLite:
- Foreign keys are switched on (`PRAGMA foreign_keys`).
- `UNIQUE` on reservation codes and recipient phone numbers.
- `CHECK` constraints stop negative stock and zero-quantity reservations.

Reserving and cancelling run inside a **transaction**, so the reservation, the stock change and the timeline entry are saved together or not at all.

### Reservation-to-collection flow

```mermaid
flowchart TD
    A[Donor lists surplus food] --> B[Recipient searches / filters listings]
    B --> C{Bags available?}
    C -- No --> B
    C -- Yes --> D[Choose quantity, name, phone, pickup time]
    D --> E{Valid input and time inside window?}
    E -- No --> D
    E -- Yes --> F[(Transaction: check stock, save reservation,<br/>reduce stock, log RESERVED)]
    F --> G[Show reservation code]
    G --> H{Who collects?}
    H -- Volunteer --> I[Volunteer: Start Transit<br/>status IN_TRANSIT]
    I --> J[Volunteer enters recipient's code]
    H -- Recipient at donor --> J
    J --> K{Code matches?}
    K -- No --> J
    K -- Yes --> L[Status COLLECTED, timeline updated]
    G -. cancel .-> M[Status CANCELLED, bags returned to stock]
    I -. cancel .-> M
    L --> N[History & impact updated]
```

### Status lifecycle

`RESERVED → IN_TRANSIT → COLLECTED`. `RESERVED → COLLECTED` is also allowed when the recipient collects in person. `RESERVED` and `IN_TRANSIT` can move to `CANCELLED`. `COLLECTED` and `CANCELLED` are final. The rules live in `ReservationStatus.canMoveTo()` and are covered by unit tests.

## Project structure

```
app/src/main/java/com/example/ecobite/
├── MainActivity.kt                  bottom navigation + role switcher
├── data/
│   ├── local/EcoBiteDatabaseHelper.kt   SQLite schema, queries, transactions
│   ├── local/SampleData.kt              demo data inserted on first launch
│   └── model/                           FoodItem, Reservation, Donor, Recipient, StatusUpdate, statuses
├── ui/
│   ├── explore/   Recipient: browse, search/filter, reserve, schedule pickup
│   ├── donate/    Donor: list surplus food (with photo)
│   ├── rescue/    Volunteer: status updates, handover verification, cancel
│   ├── history/   Collections & donations history, impact summary
│   └── common/    Shared dialogs (tracking timeline, small forms)
└── util/
    ├── Validation.kt   time, phone, listing and reservation rules (no Android code, unit tested)
    ├── Impact.kt       impact totals
    └── FoodImages.kt   photo saving/loading and category illustrations
app/src/test/   ValidationTest, ModelLogicTest (20 tests)
```

## Demo script (about 5 minutes)

1. **Explore**: search "nasi", tap the *Bakery* chip, then filter the area to *Bangsar*. Reset the filters.
2. **Reserve** the pastry bag. Try 20:00 to show the pickup-window error, then pick 17:30, enter a name and phone, and confirm. Note the code.
3. **List Surplus**: tap *Auto-Fill Demo Sample*, add a photo, clear the rescue price to show the error, enter 9.00 and publish. Back in Explore, the new listing shows your photo.
4. **Rescue Ops**: on your new reservation, tap *Start Transit* (enter a volunteer name), then *Complete Handover*. Enter a wrong code first to show the check, then the right one.
5. **History**: watch the impact numbers update, tap the reservation to see its timeline, then switch to *Donations*.

## Impact figures

- **Bags rescued**: bags in `COLLECTED` reservations.
- **kg CO₂e avoided**: bags × 2.5 (an estimated factor, `ImpactCalculator.KG_CO2E_PER_BAG`).
- **Food value rescued**: the bags' full retail value.
