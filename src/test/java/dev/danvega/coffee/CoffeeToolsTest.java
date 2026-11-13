package dev.danvega.coffee;

import java.util.Map;

import io.modelcontextprotocol.modern.McpSchema.CallToolOutcome;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.ClientCapabilities;
import io.modelcontextprotocol.modern.McpSchema.ClientCapabilities.Elicitation;
import io.modelcontextprotocol.modern.McpSchema.InputRequiredResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.annotation.context.McpModernSyncRequestContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CoffeeToolsTest {

    static final ClientCapabilities CAN_SHOW_FORMS =
            new ClientCapabilities(null, null, null, new Elicitation(new Elicitation.Form(), null), null);

    CoffeeTools tools = new CoffeeTools();

    @Test
    void asksForMissingDetails() {
        var ctx = client(CAN_SHOW_FORMS, null);

        CallToolOutcome outcome = tools.orderCoffee("Latte", null, null, ctx);

        assertThat(outcome).isInstanceOf(InputRequiredResult.class);
        assertThat(((InputRequiredResult) outcome).inputRequests()).containsKey("details");
    }

    @Test
    void placesTheOrderWithTheAnswers() {
        var answers = new CoffeeTools.OrderForm("accept", Map.of("size", "Large", "milk", "Oat"));
        var ctx = client(CAN_SHOW_FORMS, answers);

        CallToolOutcome outcome = tools.orderCoffee("Latte", null, null, ctx);

        assertThat(text(outcome)).isEqualTo("Order #1: Large Latte with oat milk, $4.50. Ready in 5 minutes.");
    }

    @Test
    void cancelsWhenTheUserDeclines() {
        var ctx = client(CAN_SHOW_FORMS, new CoffeeTools.OrderForm("decline", null));

        assertThat(text(tools.orderCoffee("Latte", null, null, ctx))).contains("cancelled");
    }

    @Test
    void usesDefaultsWhenTheClientCannotShowForms() {
        var ctx = client(ClientCapabilities.NONE, null);

        assertThat(text(tools.orderCoffee("Americano", null, null, ctx))).contains("Medium Americano with whole milk");
    }

    @Test
    void rejectsDrinksThatAreNotOnTheMenu() {
        var ctx = client(CAN_SHOW_FORMS, null);

        assertThat(text(tools.orderCoffee("Mocha", null, null, ctx))).contains("don't have Mocha");
    }

    // A fake request context: what the client can do, and its answers to our form (if any)
    private static McpModernSyncRequestContext client(ClientCapabilities capabilities, CoffeeTools.OrderForm answers) {
        var ctx = mock(McpModernSyncRequestContext.class);
        when(ctx.clientCapabilities()).thenReturn(capabilities);
        when(ctx.inputResponse("details", CoffeeTools.OrderForm.class)).thenReturn(answers);
        return ctx;
    }

    private static String text(CallToolOutcome outcome) {
        return ((TextContent) ((CallToolResult) outcome).content().getFirst()).text();
    }
}
