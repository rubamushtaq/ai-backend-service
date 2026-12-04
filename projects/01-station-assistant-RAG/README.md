# Station Assistant (learning project)

A Spring Boot application where a Google Gemini agent answers questions about station officers. The agent uses two tools that look up sample data. It's built with LangChain4j.

**Sample data only.** The officers and certificates are made up. Don't put real officer or case records into the Gemini free tier, because Google may use free-tier data to improve its products.

## What it does

1. You send a question to `POST /api/agent/ask`.
2. `AgentController` passes the question to the `StationAssistant` agent.
3. LangChain4j sends the question and the tool descriptions to Gemini.
4. Gemini asks for tools as needed, such as `findOfficersByStation` and `getCertificates`.
5. LangChain4j runs the tools and sends the results back.
6. When Gemini has enough information, it returns a text answer.

## Requirements

- JDK 17 or newer (this project was tested with Java 21)
- Maven 3.6.3 or newer
- A Gemini API key from Google AI Studio

## Setup

Set your API key as an environment variable. Don't put it in the code.

```bash
export GEMINI_API_KEY=your-key-here
```

On Windows PowerShell:

```powershell
$env:GEMINI_API_KEY="your-key-here"
```

## Run the application

```bash
mvn spring-boot:run
```

Wait for the line `Started StationAssistantApplication`.

Ask a question from another terminal:

```bash
curl -X POST localhost:8080/api/agent/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "Which officers are at station S5, and when do their certificates expire?"}'
```

The response is JSON:

```json
{"answer": "..."}
```

The console prints `[tool] ...` each time the agent runs a tool. For the question above, you should see one `findOfficersByStation` line and two `getCertificates` lines.

## Run the tests

The tests call the tools directly, so they don't need an API key or internet access.

```bash
mvn test
```

## Project structure

```
src/main/java/com/example/stationassistant/
├── StationAssistantApplication.java   Starts the Spring Boot app
├── StationTools.java                  The tools the agent can call (@Tool)
├── StationAssistant.java              The agent's contract (@SystemMessage)
├── AssistantConfig.java               Creates the Gemini model and the agent
└── AgentController.java               The REST endpoint
src/main/resources/
└── application.properties             Model name and API key setting
src/test/java/com/example/stationassistant/
└── StationToolsTest.java              Tests for the tools
```

## How LangChain4j is used

| Concept | Where | What it does |
|---|---|---|
| Tool | `StationTools` | `@Tool` marks a method the model can call. `@P` describes its input. |
| Agent contract | `StationAssistant` | An interface. LangChain4j builds the implementation. |
| System instruction | `StationAssistant` | `@SystemMessage` sets the assistant's rules. |
| Model | `AssistantConfig` | `GoogleAiGeminiChatModel` connects to Gemini. |
| Agent wiring | `AssistantConfig` | `AiServices.builder(...)` connects the model, tools, and interface. |

## Configuration

`src/main/resources/application.properties`:

```properties
gemini.api-key=${GEMINI_API_KEY}
gemini.model=gemini-2.5-flash
```

**Model choice:** Gemini 3 models currently return a `thought_signature` error with this LangChain4j version (1.23.0), so the default is `gemini-2.5-flash`. If you change the model, test one question first.

## Switching providers

To use another provider, change two things:

1. The provider dependency in `pom.xml`, for example `langchain4j-anthropic` for Claude or `langchain4j-open-ai` for OpenAI.
2. The `ChatModel` bean in `AssistantConfig`, using that provider's model class.

`StationTools`, `StationAssistant`, and `AgentController` don't change.

## Known limitations

- **Sample data:** the officers and certificates are hard-coded in `StationTools`.
- **Errors:** if Gemini is overloaded (HTTP 503), the request fails with a raw exception. A production version would retry and return a friendly message.
- **No memory:** each question starts a new conversation.
- **No permissions:** a real system must check what the logged-in user is allowed to see inside each tool.

## Build a Docker image

```bash
mvn -q package -DskipTests
docker build -t station-assistant .
docker run -p 8080:8080 -e GEMINI_API_KEY=your-key station-assistant
```

## Next steps

- **RAG:** answer questions from policy documents using embeddings and a vector store.
- **Evaluation:** write 20 to 30 questions with expected answers and score the agent after each change.
- **CI/CD:** run `mvn test` and build the Docker image on every push with GitHub Actions.
- **Cloud and Kubernetes:** deploy the image and store `GEMINI_API_KEY` in the cloud's secrets service.
