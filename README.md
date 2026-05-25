
# System Design & Implementation Document: Sports Odds API
**Version:** 1.0.0  
**Target Environment:** Spring Boot 3.2.x / PostgreSQL 15 / Java 17+

---

## 1. Executive Summary & Domain Overview

The **Sports Odds API** is a high-performance RESTful microservice built to manage sports fixtures (matches) and track their associated betting market liquidities (match odds). The service acts as the core backend ledger for bookmakers, odds aggregators, or sportsbooks requiring transactional accuracy, strong schema protection, and standardized data exchange formats.

### Core Domain Architecture
The application splits its data architecture into two main business contexts managed via an encapsulated relational hierarchy:




```
              ┌─────────────────┐
              │      MATCH      │  (The Core Sporting Event)
              └────────┬────────┘
                       │
                       │  1
                       │
                       │  N
              ┌────────▼────────┐
              │   MATCH ODDS    │  (The Betting Liquidities)
              └─────────────────┘

```



---

## 2. System Rules, Constraints & Core Assumptions

To prevent data corruption, orphan rows, and inconsistent race conditions across parallel betting feeds, the following strict invariants are applied at both the application (JVM) and database (PostgreSQL) layers.

### 2.1 Match Entity Invariants
* **Logical Deduplication Constraint (`UK_match_teams_date`):** A match is uniquely defined by a combination of `team_a`, `team_b`, and `match_date`. The system will explicitly block and reject any attempt to insert a duplicate match for the same two teams on the exact same calendar day, throwing an `HTTP 409 Conflict`.
* **Internal Data Optimization vs API Presentation:**
    * **Database Engine Layer:** Sports types are converted and stored as compressed 4-byte integers (`INT`) using a dedicated JPA `AttributeConverter` (`FOOTBALL = 1`, `BASKETBALL = 2`, `TENNIS = 3`). This reduces indexing overhead and ensures optimal join velocities.
    * **Network Payload Layer:** The API abstracts the underlying database integers completely. Payloads consume and emit clean, human-readable strings (e.g., `"FOOTBALL"`) via Jackson `@JsonValue` mappings to simplify client consumption.
* **Temporal Formatting:** Dates and times are explicitly formatted across all network exchanges to eliminate timezone interpretation ambiguity:
    * `matchDate`: Expected strictly as `dd/MM/yyyy` (e.g., `25/10/2026`).
    * `matchTime`: Expected strictly as 24-hour format `HH:mm` (e.g., `21:00`).

### 2.2 MatchOdds Entity Assumptions
* **One-to-Many Relationship Framework:** A single `Match` can possess zero, one, or many distinct `MatchOdds` records. This models real-world sportsbooks where a single match holds diverse lines (e.g., Match Winner, Over/Under, Handicap).
* **Lifecycle Cascading Ownership:** The `Match` entity is the absolute aggregate root. If a match is deleted, all child odds rows are automatically deleted from PostgreSQL (`CascadeType.ALL` + `orphanRemoval = true`).
* **Uniqueness Invariant:** A match cannot have conflicting active entries for the same precise market slice. The system relies on a compound unique constraint spanning `[match_id, specifier]` to ensure market integrity.

---

## 3. Comprehensive API Lifecycle & Interface Design

### 3.1 Match Controller Endpoint Blueprint

#### CREATE MATCH [POST `/api/matches`]
Creates a new sporting fixture if no duplicate match exists for those teams on that date.
* **Request Body:**
    ```json
    {
      "description": "Real Madrid vs Barcelona",
      "matchDate": "25/10/2026",
      "matchTime": "21:00",
      "teamA": "Real Madrid",
      "teamB": "Barcelona",
      "sport": "FOOTBALL"
    }
    ```
* **Response (HTTP 201 Created):**
    ```json
    {
      "id": 142,
      "description": "Real Madrid vs Barcelona",
      "matchDate": "25/10/2026",
      "matchTime": "21:00",
      "teamA": "Real Madrid",
      "teamB": "Barcelona",
      "sport": "FOOTBALL",
      "matchOdds": []
    }
    ```
* **Error Response (HTTP 409 Conflict - Duplicate Constraint Violated):**
    ```json
    {
      "status": 409,
      "error": "Conflict",
      "message": "A match between these two teams already exists on this date."
    }
    ```

#### GET ALL MATCHES [GET `/api/matches`]
Retrieves a complete collection of stored matches along with their nested collections of odds.
* **Response (HTTP 200 OK):**
    ```json
    [
      {
        "id": 142,
        "description": "Real Madrid vs Barcelona",
        "matchDate": "25/10/2026",
        "matchTime": "21:00",
        "teamA": "Real Madrid",
        "teamB": "Barcelona",
        "sport": "FOOTBALL",
        "matchOdds": [
          {
            "id": 801,
            "specifier": "HOME_WIN",
            "odd": 2.15
          }
        ]
      }
    ]
    ```

#### GET MATCH BY ID [GET `/api/matches/{id}`]
Retrieves a single target match record.
* **Response (HTTP 200 OK):**
    ```json
    {
      "id": 142,
      "description": "Real Madrid vs Barcelona",
      "matchDate": "25/10/2026",
      "matchTime": "21:00",
      "teamA": "Real Madrid",
      "teamB": "Barcelona",
      "sport": "FOOTBALL",
      "matchOdds": []
    }
    ```
* **Error Response (HTTP 404 Not Found):**
    ```json
    {
      "status": 404,
      "error": "Not Found",
      "message": "Match with identifier 142 could not be located."
    }
    ```

#### UPDATE MATCH [PUT `/api/matches/{id}`]
Modifies an existing match resource state.
* **Request Body:**
    ```json
    {
      "description": "Real Madrid vs Barcelona El Clasico",
      "matchDate": "25/10/2026",
      "matchTime": "21:30",
      "teamA": "Real Madrid",
      "teamB": "Barcelona",
      "sport": "FOOTBALL"
    }
    ```
* **Response (HTTP 200 OK):**
    ```json
    {
      "id": 142,
      "description": "Real Madrid vs Barcelona El Clasico",
      "matchDate": "25/10/2026",
      "matchTime": "21:30",
      "teamA": "Real Madrid",
      "teamB": "Barcelona",
      "sport": "FOOTBALL",
      "matchOdds": []
    }
    ```

#### DELETE MATCH [DELETE `/api/matches/{id}`]
Removes a match and cascades down to purge all child odds records.
* **Response (HTTP 204 No Content):** No payload returned.
* **Error Response (HTTP 404 Not Found):** Thrown explicitly if the ID does not exist, guaranteeing non-destructive processing states.

---

### 3.2 MatchOdds Controller Endpoint Blueprint

To maintain modular mapping and avoid massive, unmanageable payloads on the parent resource, odds modifications are handled via a decoupled sub-resource route: `/api/matches/{matchId}/odds`.

#### CREATE MATCH ODDS [POST `/api/matches/{matchId}/odds`]
Appends a new betting liquid line entry to an explicitly validated match container.
* **Request Body:**
    ```json
    {
      "specifier": "HOME_WIN",
      "odd": 1.95
    }
    ```
* **Response (HTTP 201 Created):**
    ```json
    {
      "id": 801,
      "specifier": "HOME_WIN",
      "odd": 1.95
    }
    ```
* **Error Response (HTTP 404 Not Found - Parent Missing):**
    ```json
    {
      "status": 404,
      "error": "Not Found",
      "message": "Cannot assign odds. Parent Match ID 999 does not exist."
    }
    ```

#### GET ODDS BY MATCH [GET `/api/matches/{matchId}/odds`]
Fetches all active betting markets for the designated fixture.
* **Response (HTTP 200 OK):**
    ```json
    [
      {
        "id": 801,
        "specifier": "HOME_WIN",
        "odd": 1.95
      },
      {
        "id": 802,
        "specifier": "AWAY_WIN",
        "odd": 3.40
      }
    ]
    ```

#### UPDATE ODDS VALUE [PUT `/api/matches/{matchId}/odds/{oddsId}`]
Alters a market's numeric value as the betting pool moves.
* **Request Body:**
    ```json
    {
      "specifier": "HOME_WIN",
      "odd": 1.80
    }
    ```
* **Response (HTTP 200 OK):**
    ```json
    {
      "id": 801,
      "specifier": "HOME_WIN",
      "odd": 1.80
    }
    ```

#### DELETE ODDS ENTRY [DELETE `/api/matches/{matchId}/odds/{oddsId}`]
Removes a single specified market option line without altering the master parent match event data.
* **Response (HTTP 204 No Content):** No payload returned.

---

## 4. Implementation Specifications & Serialization Architecture

To maintain a secure bidirectional object translation model and prevent infinite cyclic recursion loops during Jackson JSON rendering, the domain relationships employ explicit serialization directives:

* **Parent Handling (`Match.java`):** Decorated with `@JsonManagedReference`. This signals to Jackson that the match is the primary serializer ownership container responsible for formatting child parameters down the stream layout.
* **Child Handling (`MatchOdds.java`):** Decorated with `@JsonBackReference` on the `@ManyToOne` private `Match match` field mapping instance. This halts back-tracking evaluation loops during response formatting, omitting the parent object's payload layout from printing recursively inside individual child elements.
* **Data Integrity Mapping:** Every transaction bound to an input payload is processed via isolated transactional boundaries (`@Transactional`). This guarantees that any database constraint failures roll back the current execution scope, ensuring complete application data consistency.

```