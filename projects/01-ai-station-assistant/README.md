# Station Assistant (learning project)

A Spring Boot app that uses Google Gemini as an agent. The agent can call two tools to look up sample officer data and answer questions about it.

Uses sample data only. Do not put real officer or case records into the Gemini free tier.

## Run it

1. Get a Gemini API key from Google AI Studio.
2. Set the key and start the app:

```bash
export GEMINI_API_KEY=your-key
mvn spring-boot:run
```

3. Ask a question from another terminal:

```bash
curl -X POST localhost:8080/api/agent/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "Which officers are at station S5, and when do their certificates expire?"}'
```

The console prints `[agent calls ...]` each time the agent uses a tool.

## Run the tests (no API key needed)

```bash
mvn test
```

## Build a Docker image

```bash
mvn -q package -DskipTests
docker build -t station-assistant .
docker run -p 8080:8080 -e GEMINI_API_KEY=your-key station-assistant
```

## How the code maps to the job list

| Skill | Where |
|---|---|
| Java and Spring Boot, REST API | `AgentController`, `StationAssistantApplication` |
| Calling an LLM provider (Gemini) | `GeminiClient` |
| Tools and agents | `StationTools` (the tools), `AgentService` (the loop) |
| Docker | `Dockerfile` |
| Testing | `StationToolsTest` |

## Next stages

- **RAG:** load policy documents, create embeddings, retrieve matching passages, answer with sources.
- **Evaluation:** write 20 to 30 questions with expected answers and report the score after each prompt change.
- **CI/CD:** a GitHub Actions workflow that runs `mvn test` and builds the Docker image on each push.
- **Cloud and Kubernetes:** deploy the image and store `GEMINI_API_KEY` in the cloud's secrets service.
