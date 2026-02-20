# UndoSchool Backend Developer Assignment

Spring Boot + Elasticsearch implementation for:
- Assignment A: course indexing + filtered search + pagination + sorting
- Assignment B (Bonus): autocomplete suggest + fuzzy text search

## Tech Stack

- Java 17
- Spring Boot 3.5.x
- Spring Web
- Spring Data Elasticsearch
- Jackson
- Lombok
- Elasticsearch 8.x (Docker)

## Project Structure

```text
src/main/java/com/undoschool
  ├── backend
  │   └── BackendApplication.java
  ├── controller
  │   └── SearchController.java
  ├── document
  │   ├── CourseDocument.java
  │   └── CourseType.java
  ├── repository
  │   └── CourseRepository.java
  └── service
      ├── CourseIndexingService.java
      ├── CourseService.java
      └── dto
          ├── CourseSearchResponse.java
          └── CourseSummary.java
```

## 1) Start Elasticsearch Locally

From project root:

```bash
docker-compose up -d
```

Verify Elasticsearch is running:

```bash
curl http://localhost:9200
```

Expected response should include cluster metadata and version details.

## 2) Configure Spring Boot Elasticsearch Connection

`src/main/resources/application.properties`:

```properties
spring.elasticsearch.uris=http://localhost:9200
```

The project already includes this property.

## 3) Sample Data

File: `src/main/resources/sample-courses.json`

- Contains 60 course objects (requirement was at least 50)
- Fields per object:
  - `id`
  - `title`
  - `description`
  - `category`
  - `type` (`ONE_TIME`, `COURSE`, `CLUB`)
  - `gradeRange`
  - `minAge`
  - `maxAge`
  - `price`
  - `nextSessionDate` (ISO-8601)

## 4) Run Spring Boot App

```bash
./mvnw spring-boot:run
```

On startup, `CourseIndexingService`:
- reads `sample-courses.json`
- populates completion field (`suggest`) from title
- clears and re-indexes documents into `courses` index

Console log:

```text
Indexed 60 sample courses into Elasticsearch.
```

## 5) Search API

Endpoint:

```http
GET /api/search
```

Supported query parameters:

- `q` (keyword search on `title` and `description`, fuzzy enabled)
- `minAge`, `maxAge`
- `category`
- `type` (`ONE_TIME`, `COURSE`, `CLUB`)
- `minPrice`, `maxPrice`
- `startDate` (ISO-8601)
- `sort` (`upcoming`, `priceAsc`, `priceDesc`)
- `page` (default `0`)
- `size` (default `10`)

Default sort: `upcoming` (`nextSessionDate` ascending)

### Example: basic keyword search

```bash
curl "http://localhost:8080/api/search?q=math"
```

### Example: filters + sorting + pagination

```bash
curl "http://localhost:8080/api/search?category=Science&type=COURSE&minPrice=20&maxPrice=100&minAge=8&maxAge=12&startDate=2026-03-10T00:00:00Z&sort=priceAsc&page=0&size=5"
```

### Example response shape

```json
{
  "total": 12,
  "courses": [
    {
      "id": "14",
      "title": "Science Lab 14",
      "category": "Science",
      "price": 50.9,
      "nextSessionDate": "2026-03-27T15:00:00Z"
    }
  ]
}
```

## 6) Bonus: Autocomplete Suggest API

Endpoint:

```http
GET /api/search/suggest?q={partialTitle}
```

Uses Elasticsearch completion suggester on `suggest` field.

Example:

```bash
curl "http://localhost:8080/api/search/suggest?q=sci"
```

Example response:

```json
[
  "Science Lab 2",
  "Science Lab 8",
  "Science Lab 14"
]
```

## 7) Bonus: Fuzzy Search

Fuzzy matching is enabled for `q` in `/api/search` using `fuzziness=AUTO`.

Example typo query:

```bash
curl "http://localhost:8080/api/search?q=langauge"
```

This still returns relevant language courses.

## 8) Build and Test

Run tests:

```bash
./mvnw test
```

Run packaged build:

```bash
./mvnw clean package
```

## 9) Stop Elasticsearch

```bash
docker-compose down
```

## Video Demo Checklist (for submission)

- Elasticsearch running (`docker-compose up -d`)
- Spring Boot app startup
- Sample data indexing log
- `/api/search` with filters, sorting, pagination
- `/api/search/suggest` + typo tolerant search
