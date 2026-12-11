# MCP Coffee Orders

A small coffee shop MCP server. Ask your AI assistant to order a latte. The server asks you for the size and milk with a form.

It runs on the new MCP 2026-07-28 protocol. There are no sessions and no `initialize` handshake. When the server needs more input, it doesn't hold a connection open. It answers "input required", and the client sends the same call again with your answers.

## Tested with

Java 25, Spring Boot 4.2.0, Spring AI 2.1.0 (MCP Java SDK 2.2.0). Client: Claude Code 2.1.329.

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
2. `order-coffee` returns `"resultType": "input_required"` with a form for the size and milk.
3. The same call with `inputResponses` places the order.

Each request carries the protocol version, the client's capabilities and the client info in `params._meta`, plus a few `Mcp-*` headers. That's how a server with no sessions knows who it's talking to.

## Run two instances

This is the reason the protocol dropped sessions. With no session to remember, any instance can answer any call. You don't need sticky sessions on your load balancer.

Build the jar, then start two copies in two terminals:

```bash
./mvnw package
```

```bash
java -jar target/mcp-coffee-orders-0.0.1-SNAPSHOT.jar --server.port=8080
```

```bash
java -jar target/mcp-coffee-orders-0.0.1-SNAPSHOT.jar --server.port=8081
```

Run requests 4 and 5 in [requests.http](requests.http). The form comes from 8081 and the answers go to 8080. The order goes through, because the retry carries everything the server needs: the arguments, the answers and the client's capabilities.

### Compare with the old protocol

The same jar can run the old 2025-11-25 protocol, which uses sessions. Start two more copies:

```bash
java -jar target/mcp-coffee-orders-0.0.1-SNAPSHOT.jar --server.port=8082 --spring.ai.mcp.server.protocol=STREAMABLE
```

```bash
java -jar target/mcp-coffee-orders-0.0.1-SNAPSHOT.jar --server.port=8083 --spring.ai.mcp.server.protocol=STREAMABLE
```

Run [old-protocol.http](old-protocol.http). You open a session on 8082 and list the tools there. Then you send the same call with the same session id to 8083. It answers 404 "Session not found", because only 8082 knows that session.

## Which protocol?

`spring.ai.mcp.server.protocol` has four values. The default is `STREAMABLE`.

| Protocol | What it is | Clients |
| --- | --- | --- |
| `SSE` | The first HTTP transport. Deprecated. `GET /sse` gives you a `/mcp/message?sessionId=...` URL to post to. | The oldest ones |
| `STREAMABLE` | Streamable HTTP with sessions. `initialize` returns an `Mcp-Session-Id`, and the server can call the client back (forms, sampling, notifications). Scaling out needs sticky sessions. | Today's clients |
| `STATELESS` | The same older protocol with no session. Any instance can answer, but the server can't call the client back. | Today's clients |
| `MODERN` | The 2026-07-28 spec. No sessions, and the server can still ask the user, with ask and retry. Not stable yet. | New clients only |

So should you always pick `MODERN`? Not yet. Your clients decide, not your server. A `MODERN` server only speaks the new spec, and an older client gets HTTP 400. Here's a simple rule:

- New server, and your clients speak 2026-07-28? Use `MODERN`.
- Clients on the older spec? Stay on `STREAMABLE`, the default.
- Need to scale out, and your tools never ask the user anything? Use `STATELESS`.
- Use `SSE` only for an old client that needs it.

Plain tools work on all four. `get-menu` returns its menu whichever protocol you pick. Only a tool that asks ties you to `MODERN`. `order-coffee` takes a `McpModernSyncRequestContext`, which only `MODERN` provides. On the other three it returns an error, because the context is null.

## How the order tool works

The `order-coffee` tool in [CoffeeTools.java](src/main/java/dev/danvega/coffee/CoffeeTools.java) takes only the drink. It can end four ways:

| Situation | What the tool returns |
| --- | --- |
| The first call | An `InputRequiredResult` with a form for the size and milk |
| The client sends the call again with answers | The order |
| The user declines the form | "Your order is cancelled" |
| The client can't show forms | Nothing. The SDK stops the call with a "Missing required client capability" error |

The tool returns `CallToolOutcome` instead of `String`. That's what lets one method return either a normal result or an `InputRequiredResult`. `requiredCapabilities = McpClientCapability.ELICITATION_FORM` on `@McpTool` tells the SDK that only clients that can show forms may call it, so the tool doesn't need its own check.

## Where to look

- [CoffeeTools.java](src/main/java/dev/danvega/coffee/CoffeeTools.java) has the `get-menu` and `order-coffee` tools. This is the MCP part.
- [CoffeeShop.java](src/main/java/dev/danvega/coffee/CoffeeShop.java) has the menu, the orders and the form. It knows nothing about MCP.
- [application.yaml](src/main/resources/application.yaml) turns on the new protocol with `protocol: MODERN`.
- [CoffeeToolsTest.java](src/test/java/dev/danvega/coffee/CoffeeToolsTest.java) tests each way an order can go.

## Good to know

- The Spring AI docs still mark the modern server as "not considered stable yet". This demo uses the sync API.
- A server in `MODERN` mode only speaks 2026-07-28. A client that sends `initialize` gets HTTP 400.
- In headless mode (`claude -p`) Claude Code can't show the form. It answers "cancel", so the order is cancelled.
- At startup you'll see a warning that `HmacRequestStateCodec` has no key. This demo doesn't use request state, so it's safe to ignore, even with two instances. If your tool does use request state, give every instance the same `spring.ai.mcp.server.modern.request-state-secret`. Otherwise a retry has to go back to the instance that asked.
- Orders live in memory, so each instance counts its own order numbers. Both instances hand out Order #1. The protocol is stateless, but your app's data still needs a shared store like a database. This is demo code, not a real shop.
