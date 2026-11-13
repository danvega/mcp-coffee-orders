# MCP Coffee Orders

A small coffee shop MCP server. Ask your AI assistant to order a latte. If you didn't say a size or milk, the server asks you with a form.

It runs on the new MCP 2026-07-28 protocol. There are no sessions and no `initialize` handshake. When the server needs more input, it doesn't hold a connection open. It answers "input required", and the client sends the same call again with your answers.

## Tested with

Java 25, Spring Boot 4.2.0-RC2, Spring AI 2.1.0-RC2 (MCP Java SDK 2.2.0-M2). Client: Claude Code 2.1.317.

## What you need

- JDK 25 or later
- An MCP client that speaks 2026-07-28, such as Claude Code. Many clients still use the old protocol and can't connect to this server yet.

## Run it

```bash
./mvnw spring-boot:run
```

The MCP endpoint is `http://localhost:8080/mcp`.

## Try it

### From Claude Code

The project has a `.mcp.json`, so start Claude Code in this folder and approve the `coffee-orders` server. Then ask:

```
Order me a latte from coffee-orders
```

Claude Code shows a form that asks for the size and milk. Fill it in, and you get something like:

```
Order #1: Large Latte with oat milk, $4.50. Ready in 5 minutes.
```

### By hand

Open [requests.http](requests.http) in IntelliJ and run the three requests in order:

1. `server/discover` tells you what the server can do. It replaces `initialize`.
2. `order-coffee` without a size or milk returns `"resultType": "input_required"` with a form.
3. The same call with `inputResponses` places the order.

Each request carries the protocol version, the client's capabilities and the client info in `params._meta`, plus a few `Mcp-*` headers. That's how a server with no sessions knows who it's talking to.

## How the order tool works

The `order-coffee` tool in [CoffeeTools.java](src/main/java/dev/danvega/coffee/CoffeeTools.java) can end three ways:

| Situation | What the tool returns |
| --- | --- |
| Size or milk is missing | An `InputRequiredResult` with a form for the missing fields |
| The client sends the call again with answers | The order |
| The client can't show forms | The order, with Medium and Whole milk as defaults |

The tool returns `CallToolOutcome` instead of `String`. That's what lets one method return either a normal result or an `InputRequiredResult`.

## Where to look

- [CoffeeTools.java](src/main/java/dev/danvega/coffee/CoffeeTools.java) has the `get-menu` and `order-coffee` tools.
- [application.yaml](src/main/resources/application.yaml) turns on the new protocol with `protocol: MODERN`.
- [CoffeeToolsTest.java](src/test/java/dev/danvega/coffee/CoffeeToolsTest.java) tests each way an order can go.

## Good to know

- Spring AI 2.1.0-RC2 is a release candidate. The modern protocol only works with the sync API (`type: ASYNC` fails at startup).
- A server in `MODERN` mode only speaks 2026-07-28. A client that sends `initialize` gets HTTP 400.
- In headless mode (`claude -p`) Claude Code can't show the form. It answers "cancel", so the order is cancelled.
- At startup you'll see a warning that `HmacRequestStateCodec` has no key. This demo doesn't use request state, so it's safe to ignore here. If you run more than one instance and use request state, set `spring.ai.mcp.server.modern.request-state-secret`.
- Orders live in memory and the order number resets when the app restarts. This is demo code, not a real shop.
