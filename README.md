# Company Data Search Service

A small Spring Boot service that searches for UK companies, scrapes their details
from [Companies House](https://find-and-update.company-information.service.gov.uk/),
stores the results, and returns them as JSON. Repeated searches are served from
the database instead of hitting Companies House again.

## What it does

1. Takes a search query from the user.
2. Scrapes the Companies House search results to find matching companies.
3. For each company, scrapes and combines its overview, officers, and persons
   with significant control (PSC).
4. Stores everything in PostgreSQL so the same query isn't scraped twice.
5. Returns the companies as JSON.

## Tech stack

- Java 21, Spring Boot 3.3
- Spring Web (REST), Spring Data JPA (Hibernate)
- PostgreSQL (via Docker Compose)
- [Jsoup](https://jsoup.org/) for fetching and parsing HTML
- JUnit 5 + AssertJ, H2 for the data-layer test

## How to run

### Prerequisites

- Java 21+
- Maven 3.9+
- Docker (for PostgreSQL)

### 1. Start the database

```bash
docker compose up -d
```

This starts PostgreSQL on `localhost:5432` with database/user/password all set to
`company_search` (see `docker-compose.yml`). On startup, Flyway runs
`db/migration/V1__initial_schema.sql` and creates the schema, then Hibernate validates the
mapping (`ddl-auto: validate`).

If you previously ran an older `ddl-auto: update` version locally, reset the
PostgreSQL volume once so Flyway can initialize cleanly:

```bash
docker compose down -v
docker compose up -d
```

### 2. Run the application

```bash
mvn spring-boot:run
```

The service starts on `http://localhost:8080`.

### Configuration

All scraper settings live under `scraper.*` in
[`application.yml`](src/main/resources/application.yml):

| Property | Default | Meaning |
|---|---|---|
| `scraper.max-companies` | `100` | Max companies fetched per query |
| `scraper.request-delay` | `500ms` | Delay between requests (politeness) |
| `scraper.cache-ttl` | `24h` | How long stored data stays fresh |
| `scraper.user-agent` | _(set)_ | User-Agent header sent to Companies House |
| `scraper.fetch-psc` | `true` | Whether to also fetch PSCs |

> **Tip for a quick demo:** the first search for a popular term can be slow,
> because fetching 100 companies × 3 pages each with a polite delay adds up.
> Lower the cap to see results faster, e.g.:
> `mvn spring-boot:run -Dspring-boot.run.arguments="--scraper.max-companies=3"`

Database connection can be overridden with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
environment variables.

## API

### `GET /api/companies/search`

| Parameter | Required | Default | Description |
|---|---|---|---|
| `q` | yes | – | The search query |
| `forceRefresh` | no | `false` | If `true`, bypass the cache and re-scrape |

#### Example request

```bash
curl "http://localhost:8080/api/companies/search?q=monzo"
```

#### Example response (trimmed)

```json
[
  {
    "companyNumber": "09446231",
    "name": "MONZO BANK LIMITED",
    "previousNames": ["FOCUS FS LIMITED"],
    "status": "Active",
    "type": "Private limited Company",
    "registeredOfficeAddress": "Broadwalk House, 5 Appold Street, London, England, EC2A 2AG",
    "incorporatedOn": "2015-02-18",
    "dissolvedOn": null,
    "sicCodes": ["64191 - Banks"],
    "officers": [
      {
        "name": "BLOMFIELD, Thomas",
        "role": "Director",
        "status": "Active",
        "appointedOn": "2015-02-18"
      }
    ],
    "personsWithSignificantControl": [
      {
        "name": "Monzo Bank Holding Group Limited",
        "naturesOfControl": [
          "Ownership of shares – 75% or more",
          "Ownership of voting rights - 75% or more",
          "Right to appoint or remove directors"
        ]
      }
    ],
    "fetchedAt": "2026-05-22T10:00:00Z"
  }
]
```

#### Errors

| Status | When |
|---|---|
| `400 Bad Request` | `q` is missing or blank |
| `502 Bad Gateway` | Companies House could not be reached for the search |

## Caching & freshness strategy

I cache at two levels and use a single time-to-live (TTL, default 24h) to balance
"don't scrape twice" against "don't serve stale data":

- **Query level** — a `search_query` row remembers which companies a normalized
  query returned. If the same query comes again within the TTL, I return the
  stored companies and never touch Companies House.
- **Company level** — each company is stored under its company number (the
  primary key). When a search has to scrape, I still skip any company whose
  stored copy is younger than the TTL. This also means a company that shows up in
  two different searches is stored only once (de-duplication for free).

Once data is older than the TTL it is re-scraped on the next search, so a company
that became dissolved is picked up within at most a day. `forceRefresh=true`
bypasses both checks. The query text is normalized (trimmed, lower-cased,
whitespace collapsed) so `"Monzo"` and `" monzo "` share one cache entry.

## Politeness

Companies House is a free public service, so the scraper:

- sends a meaningful `User-Agent` header,
- waits `request-delay` between every request,
- stops after at most `max-companies` (100) companies per query.

All HTTP requests go through a single method in `CompaniesHouseScraper`, so these
rules apply everywhere.

## A note on the official API

Companies House also offers a free official REST API. I deliberately went with
scraping because that's what the task asked for (and it's a better demonstration
of HTML parsing). For a real product I'd prefer the API — it returns structured
JSON and won't break when the website's markup changes, which is the main
fragility of the scraping approach.

## Project structure

```
controller/  REST endpoint
service/     CompanySearchService (orchestration) + CompanyStore (DB access)
scraper/     CompaniesHouseScraper (HTTP) + CompaniesHouseParser (HTML -> objects)
repository/  Spring Data JPA repositories
model/       JPA entities (Company, Officer, PSC, SearchQuery)
dto/         response records + mapper
exception/   GlobalExceptionHandler + ScrapingException
config/      ScraperProperties
```

The scraping is split into a `CompaniesHouseScraper` (does the network and the
politeness) and a `CompaniesHouseParser` (pure HTML-to-object, no I/O). I split
them so the parser — the part most likely to break if the site changes — can be
unit tested against saved sample pages without any network calls.

The transactional database work lives in `CompanyStore`, separate from the
network orchestration in `CompanySearchService`, so no database transaction is
held open while waiting on slow HTTP requests.

## Testing

```bash
mvn test
```

- **Parser tests** run against real Companies House pages saved under
  `src/test/resources/sample`, so they test the actual markup offline.
- **De-dup test** (`@DataJpaTest` on H2) proves a company returned by two queries
  is stored once and that re-saving a company number updates rather than
  duplicates.
- **Controller test** (`@WebMvcTest` + MockMvc) checks the HTTP contract and
  validation.

## What was the hardest part?

Two things. First, finding the right CSS selectors: the search results, overview,
officers, and PSC pages each have their own markup, so I saved real pages and
worked out the selectors against them (the officers and PSC pages turned out to
share the same `appointments-list` structure, just with different id prefixes).

Second, the JPA mapping around caching. Using eager `List` collections caused
Hibernate's `MultipleBagFetchException`, and I didn't want a long-lived
transaction open during slow scraping. I settled on lazy collections plus a
separate `CompanyStore` bean whose short transactions do the entity-to-DTO
mapping, which keeps network work outside any transaction.

## What I didn't finish / would improve with more time

- **Multiple queries per request** — I focused on doing one query well.
- **Concurrency** — companies are fetched sequentially; with more time I'd fetch
  them in parallel (within the politeness limits) to speed up the first search.
- **Richer error reporting** — failures are currently logged and the company is
  skipped; I'd surface a per-company status in the response.
- **Use the official API** as an alternative data source behind the same service.
- **More tests** — especially around the freshness/TTL boundary and `forceRefresh`.
```
