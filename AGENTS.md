# AGENTS.md

This is a beginner demo of an MCP server on the 2026-07-28 ("modern") protocol with Spring AI. People read this code to learn, so keep it small and easy to follow.

## Stack

- Java 25, Spring Boot 4.2.0-RC2, Spring AI 2.1.0-RC2 (MCP Java SDK 2.2.0-M2)
- `spring-ai-starter-mcp-server-webmvc` with `spring.ai.mcp.server.protocol: MODERN`
- Build with the Maven wrapper. If the default JDK is too old, set `JAVA_HOME` to a JDK 25 first.

## Commands

- Build and test: `./mvnw verify`
- Run: `./mvnw spring-boot:run` (MCP endpoint at `http://localhost:8080/mcp`)
- Try it: the requests in `requests.http`, or Claude Code with the project's `.mcp.json`

## Rules

1. Keep it beginner friendly. Prefer plain code over clever code. No extra layers (services, repositories, interfaces) unless the demo needs them.
2. Keep the app to two main classes: `CoffeeOrdersApplication` and `CoffeeTools`. Ask before adding more.
3. Don't add dependencies without asking.
4. Use only MCP classes and methods that exist in Spring AI 2.1.0-RC2 and MCP Java SDK 2.2.0-M2. Check the source jars if you are not sure. Don't guess from blog posts or the legacy (pre 2026-07-28) API.
5. The modern protocol is sync only. Don't add async or reactive code.
6. A tool that asks the user for input returns `CallToolOutcome` and checks `ctx.clientCapabilities()` first, so clients without forms still work.
7. Config goes in `application.yaml`, not `.properties`.
8. Writing (README, comments, commit messages): short sentences, plain words, no em dashes.
9. Commits: Dan is the only author. No `Co-Authored-By` or other attribution lines. Don't push.

## Definition of done

A change is done when all of these are true:

- `./mvnw verify` passes.
- New or changed tool behavior has a test in `CoffeeToolsTest`.
- `README.md` and `requests.http` match the code (tools, properties, sample output).
- You started the app and ran the `requests.http` calls (or the same calls with curl) against it.
- You told Dan what you changed and anything you could not check, such as the form in interactive Claude Code.
