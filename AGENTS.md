# AGENTS.md

This is a beginner demo of an MCP server on the 2026-07-28 ("modern") protocol with Spring AI. People read this code to learn, so keep it small and easy to follow.

## Stack

- Java 25, Spring Boot 4.2.0, Spring AI 2.1.0 (MCP Java SDK 2.2.0)
- `spring-ai-starter-mcp-server-webmvc` with `spring.ai.mcp.server.protocol: MODERN`
- Build with the Maven wrapper. If the default JDK is too old, set `JAVA_HOME` to a JDK 25 first.

## Commands

- Build and test: `./mvnw verify`
- Run: `./mvnw spring-boot:run` (MCP endpoint at `http://localhost:8080/mcp`)
- Two instances: `./mvnw package`, then `java -jar target/mcp-coffee-orders-0.0.1-SNAPSHOT.jar --server.port=8080` and again with `8081`
- Try it: the requests in `requests.http` (4 and 5 need both instances), `old-protocol.http` for the old session protocol, or Claude Code with the project's `.mcp.json`

## Rules

1. Keep it beginner friendly. Prefer plain code over clever code. No extra layers (services, repositories, interfaces) unless the demo needs them.
2. Keep the app to three main classes: `CoffeeOrdersApplication`, `CoffeeTools` (the MCP tools, which Dan live codes, so keep them short) and `CoffeeShop` (the menu and orders, no MCP types). Ask before adding more.
3. Don't add dependencies without asking.
4. Use only MCP classes and methods that exist in Spring AI 2.1.0 and MCP Java SDK 2.2.0. Check the source jars if you are not sure. Don't guess from blog posts or the legacy (pre 2026-07-28) API.
5. This demo uses the sync API. Don't add async or reactive code.
6. A tool that asks the user for input returns `CallToolOutcome` and sets `requiredCapabilities = McpClientCapability.ELICITATION_FORM` on `@McpTool`. The SDK then turns away clients without forms, so the tool needs no check of its own. This is a demo, so simple beats a fallback.
7. Config goes in `application.yaml`, not `.properties`.
8. Writing (README, comments, commit messages): short sentences, plain words, no em dashes.
9. Commits: Dan is the only author. No `Co-Authored-By` or other attribution lines. Don't push.

## Definition of done

A change is done when all of these are true:

- `./mvnw verify` passes.
- New or changed tool behavior has a test in `CoffeeToolsTest`.
- `README.md`, `requests.http` and `old-protocol.http` match the code (tools, properties, sample output).
- You started the app and ran the `requests.http` calls (or the same calls with curl) against it.
- You told Dan what you changed and anything you could not check, such as the form in interactive Claude Code.
