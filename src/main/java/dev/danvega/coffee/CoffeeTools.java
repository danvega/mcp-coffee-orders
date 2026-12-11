package dev.danvega.coffee;

import java.util.Map;

import io.modelcontextprotocol.modern.McpSchema.CallToolOutcome;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.ElicitFormRequest;
import io.modelcontextprotocol.modern.McpSchema.InputRequiredResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import org.springframework.ai.mcp.annotation.McpClientCapability;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.mcp.annotation.context.McpModernSyncRequestContext;
import org.springframework.stereotype.Component;

@Component
public class CoffeeTools {

    private final CoffeeShop shop;

    public CoffeeTools(CoffeeShop shop) {
        this.shop = shop;
    }

    @McpTool(name = "get-menu", description = "List the drinks on the menu with their prices")
    public String getMenu() {
        return shop.menu();
    }

    @McpTool(name = "order-coffee", description = "Order a coffee. The server asks for the size and milk.",
            requiredCapabilities = McpClientCapability.ELICITATION_FORM)
    public CallToolOutcome orderCoffee(
            @McpToolParam(description = "The drink name from get-menu, for example Latte") String drink,
            McpModernSyncRequestContext ctx) {

        if (!shop.hasDrink(drink)) {
            return text("Sorry, we don't have " + drink + ". Try get-menu.");
        }

        // 2nd round trip: the client sends the same call again, plus the answers
        OrderForm form = ctx.inputResponse("details", OrderForm.class);
        if (form != null) {
            if (!"accept".equals(form.action())) {
                return text("No problem. Your order is cancelled.");
            }
            String size = form.content().get("size");
            String milk = form.content().get("milk");
            return text(shop.order(drink, size, milk));
        }

        // 1st round trip: ask the user for the size and milk
        return InputRequiredResult.builder()
                .elicit("details", ElicitFormRequest.builder("A few details for your " + drink, shop.orderForm()).build())
                .build();
    }

    private static CallToolResult text(String message) {
        return CallToolResult.builder()
                .addContent(TextContent.builder(message).build())
                .build();
    }

    // What the client sends back for our form: accept, decline or cancel, plus the fields
    public record OrderForm(String action, Map<String, String> content) {
    }
}
