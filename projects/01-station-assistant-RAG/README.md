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

**1. Indexing (once, at startup)**
- The manual is split into pieces of about 300 tokens, with 30 tokens of overlap so ideas aren't cut in half.
- Each piece is sent to the Gemini embedding model, which returns an *embedding*: a list of numbers that represents the piece's meaning.
- Each piece and its embedding are stored in an in-memory embedding store.

**2. Retrieval (for each question)**
- The question is turned into an embedding too.
- The store returns the three pieces whose embeddings are closest to the question's embedding.
- Closeness is measured by meaning, so the question doesn't need to use the same words as the manual.

**3. Augmentation (for each question)**
- The three pieces are added to the question as context.
- Gemini answers using only those pieces, and the system instruction tells it to say when the answer isn't there.

```
Indexing (startup):   manual -> split -> embed each piece -> store
Question:             question -> embed -> find 3 closest pieces
Answer:               question + those 3 pieces -> Gemini -> answer
```

## Files

```
src/main/java/com/example/stationassistant/rag/
├── RagConfig.java          Builds the embedding model, store, ingestion, and retriever
├── PolicyAssistant.java    The assistant contract and its system instruction
└── RagController.java      The REST endpoint
src/main/resources/policies/
└── station-procedures.txt  The document the assistant searches
src/test/java/com/example/stationassistant/rag/
└── PolicyDocumentTest.java Checks the document is on the classpath (no API call)
```

## Setup

The RAG code uses the same setup as the agent: a Gemini API key in the `GEMINI_API_KEY` environment variable, and the `langchain4j` core and `langchain4j-google-genai` modules from `pom.xml`. The embedding model is `gemini-embedding-001`.

## Run it

```bash
export GEMINI_API_KEY=your-key-here
mvn spring-boot:run
```

Startup takes a few seconds longer than usual, because the manual is embedded once at startup. That uses a small amount of your free quota.

## Try it

Ask a question the manual answers:

```bash
curl -X POST localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "Can an officer drive a patrol car if their driving certificate has expired?"}'
```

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

The test only checks that the manual is on the classpath. It doesn't call Gemini.

## Settings you can change

In `RagConfig.java`:

| Setting | Current value | Effect |
|---|---|---|
| `DocumentSplitters.recursive(300, 30)` | 300 tokens, 30 overlap | Smaller pieces find more specific matches. Larger pieces keep more context. |
| `maxResults(3)` | 3 pieces | More pieces give the model more context, but cost more tokens. |

After changing a setting, restart the app so the manual is indexed again.

## Limitations

- **Data is lost on restart.** The in-memory store is rebuilt from the manual every time the app starts. A production system stores embeddings in a database, such as PostgreSQL with pgvector.
- **Only one document.** The code loads one file. Loading several files would mean reading a list of files and adding a source name to each piece.
- **No relevance threshold.** The retriever always returns the three closest pieces, even if none is a good match. The assistant's instruction helps, but a minimum score would reject weak matches.
- **Beta library.** The embedding model comes from the experimental `langchain4j-google-genai` module, so its classes may change.

## Next steps

- **Show sources:** add the section title to each piece, so the answer can cite it reliably.
- **Store in a database:** use pgvector in Docker so the index survives restarts.
- **Evaluate:** write 20 questions with known answers, including some the manual doesn't cover, and score the answers after each change.
