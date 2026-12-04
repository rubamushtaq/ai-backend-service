# Station Assistant: RAG (Retrieval-Augmented Generation)

This part of the project answers questions from a document, the station procedures manual, instead of from the AI model's general knowledge. The model reads only the passages that match each question, so its answers come from your documents.

**Sample data only.** The manual in `src/main/resources/policies/station-procedures.txt` is fictional. Don't load real procedures or case records into the Gemini free tier.

## Why RAG

An AI model only knows what it learned during training. It has never read your station's procedures, so without help it would guess. RAG fixes this:

- The answers come from your documents, not from guesses.
- The assistant can name the section it used.
- You can update the manual without retraining the model.

## How it works

The process has three steps.

**1. Indexing (once, when `rag.ingest=true`)**
- The manual is split into pieces of about 300 tokens, with 30 tokens of overlap so ideas aren't cut in half.
- Each piece is sent to the Gemini embedding model, which returns an *embedding*: a list of numbers that represents the piece's meaning.
- Each piece and its embedding are saved in a PostgreSQL table that uses the pgvector extension.

**2. Retrieval (for each question)**
- The question is turned into an embedding too.
- The database returns the three pieces whose embeddings are closest to the question's embedding.
- Closeness is measured by meaning, so the question doesn't need to use the same words as the manual.

**3. Augmentation (for each question)**
- The three pieces are added to the question as context.
- Gemini answers using only those pieces, and the system instruction tells it to say when the answer isn't there.

```
Indexing (once):      manual -> split -> embed each piece -> save in PostgreSQL
Question:             question -> embed -> find 3 closest pieces
Answer:               question + those 3 pieces -> Gemini -> answer
```

## Files

```
docker-compose.yml                  Starts PostgreSQL with pgvector
init.sql                            Enables the vector extension when the database is created
src/main/java/com/example/stationassistant/rag/
├── RagConfig.java          Builds the embedding model, database store, ingestion, and retriever
├── PolicyAssistant.java    The assistant contract and its system instruction
└── RagController.java      The REST endpoint
src/main/resources/policies/
└── station-procedures.txt  The document the assistant searches
src/test/java/com/example/stationassistant/rag/
└── PolicyDocumentTest.java Checks the document is on the classpath (no API call)
```

## Prerequisites

- JDK 17 or newer
- Maven 3.6.3 or newer
- A Gemini API key from Google AI Studio
- Docker Desktop (or Docker Engine with the Compose plugin), to run PostgreSQL

## Setup

The RAG code uses the same Gemini setup as the agent: an API key in the `GEMINI_API_KEY` environment variable. The embedding model is `gemini-embedding-001`.

Set the key in the terminal you'll run the app from:

```bash
export GEMINI_API_KEY=your-key-here
```

The database settings are in `src/main/resources/application.properties`:

```properties
rag.db.host=localhost
rag.db.port=5432
rag.db.name=stationrag
rag.db.user=station
rag.db.password=station
rag.ingest=true
```

These values are for local development only. Don't use them anywhere else.

## Run it

Run these steps in order.

**1. Start the database.** From the project root, the folder that contains `docker-compose.yml`, with Docker Desktop running:

```bash
docker compose up -d
```

Check that the container is running with `docker ps`. You should see an image named `pgvector/pgvector:pg16`.

**2. Index the manual (first run only).** Make sure `rag.ingest=true` in `application.properties`, then start the app.

- In Eclipse: right-click the project and choose **Run As > Spring Boot App**.
- In a terminal: `mvn spring-boot:run`

The app embeds the manual and saves it in PostgreSQL during startup. This uses a small amount of your free quota.

**3. Ask a question.** Use any terminal. The app runs on `localhost:8080`.

```bash
curl -X POST localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "Can an officer drive a patrol car if their driving certificate has expired?"}'
```

**4. Switch to stored data.** Stop the app, set `rag.ingest=false`, and start it again using the same method as step 2. The manual is already in the database, so startup doesn't embed it again and should be faster. The same question should still get an answer.

Leave `rag.ingest=false` for normal use. If you set it to `true` on every run, the manual is saved again each time and the database fills with duplicate pieces.

To stop the database later, run `docker compose down`. Your data stays in the `pgdata` volume. To delete the data too, run `docker compose down -v`, and then the next run with `rag.ingest=true` will index the manual again.

## Try it

Ask a question the manual answers:

The answer should say no, and it should cite section 3, Driving certificate.

Ask a question the manual doesn't cover:

```bash
curl -X POST localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "What is the station budget for next year?"}'
```

The answer should say the assistant doesn't know. This shows the grounding is working: the assistant doesn't invent an answer.

## Run the tests

```bash
mvn test
```

The test only checks that the manual is on the classpath. It doesn't call Gemini or the database.

## Settings you can change

In `RagConfig.java`:

| Setting | Current value | Effect |
|---|---|---|
| `DocumentSplitters.recursive(300, 30)` | 300 tokens, 30 overlap | Smaller pieces find more specific matches. Larger pieces keep more context. |
| `maxResults(3)` | 3 pieces | More pieces give the model more context, but cost more tokens. |
| `dimension(3072)` | 3072 numbers per embedding | Must match the embedding model's output size. Change it only if you change the model. |

In `application.properties`:

| Setting | Effect |
|---|---|
| `rag.ingest` | `true` embeds and saves the manual at startup. `false` uses what's already in the database. |

After changing a splitter or retriever setting, set `rag.ingest=true` and restart, so the manual is indexed again with the new settings. The old pieces remain in the table, so for a clean rebuild run `docker compose down -v` and then start the database again.

## Troubleshooting

| Problem | Cause and fix |
|---|---|
| `Connection refused` on port 5432 | The database isn't running. Run `docker compose up -d` and start the app again. |
| Port 5432 already in use | Another PostgreSQL is running on your machine. Stop it, or change the left side of the port mapping in `docker-compose.yml` and `rag.db.port` to another number, such as `5433`. |
| Error mentioning a dimension or index size | pgvector's index may not accept 3072 dimensions. Look at the store builder options in the `langchain4j-pgvector` documentation, and check whether the builder has a `useIndex` option. |
| Maven reports a missing JDBC driver | Add a PostgreSQL driver dependency, such as `org.postgresql:postgresql`, managed by Spring Boot. |
| `Illegal character in path` | There's a trailing space in a property value, such as `gemini.model`. Remove it. |
| HTTP 503 from Gemini | The model is overloaded. Wait and try again. |

## Limitations

- **Only one document.** The code loads one file. Loading several files would mean reading a list of files and adding a source name to each piece.
- **No relevance threshold.** The retriever always returns the three closest pieces, even if none is a good match. The assistant's instruction helps, but a minimum score would reject weak matches.
- **Re-indexing isn't automatic.** If you edit the manual, you must set `rag.ingest=true` and restart. The app doesn't detect changes, and it doesn't remove old pieces.
- **Beta library.** The embedding model comes from the experimental `langchain4j-google-genai` module, so its classes may change.
- **Sample data.** The manual is fictional. Real procedures need a review of their handling and access rules first.

## Next steps

- **Show sources:** add the section title to each piece, so the answer can cite it reliably.
- **Avoid duplicate indexing:** check whether the manual is already in the table before inserting it, instead of relying on the `rag.ingest` flag.
- **Evaluate:** write 20 questions with known answers, including some the manual doesn't cover, and score the answers after each change.
