package dev.danvega.coffee;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Service;

// The coffee shop itself: the menu and the orders. It knows nothing about MCP.
@Service
public class CoffeeShop {

    private static final Map<String, Double> MENU = new TreeMap<>(Map.of(
            "Latte", 4.50,
            "Cappuccino", 4.25,
            "Americano", 3.00,
            "Cold Brew", 4.00));

    private static final List<String> SIZES = List.of("Small", "Medium", "Large");
    private static final List<String> MILKS = List.of("Whole", "Oat", "Almond", "None");

    private final AtomicInteger orderNumbers = new AtomicInteger();

    public String menu() {
        StringBuilder menu = new StringBuilder("Drinks:\n");
        MENU.forEach((drink, price) -> menu.append("- %s $%.2f%n".formatted(drink, price)));
        menu.append("Sizes: ").append(String.join(", ", SIZES)).append('\n');
        menu.append("Milk: ").append(String.join(", ", MILKS));
        return menu.toString();
    }

    public boolean hasDrink(String drink) {
        return MENU.containsKey(drink);
    }

    public String order(String drink, String size, String milk) {
        int number = orderNumbers.incrementAndGet();
        String milkText = milk.equals("None") ? "no milk" : milk.toLowerCase() + " milk";
        return "Order #%d: %s %s with %s, $%.2f. Ready in 5 minutes."
                .formatted(number, size, drink, milkText, MENU.get(drink));
    }

    // The form we show the user: pick a size and a milk (a JSON schema)
    public Map<String, Object> orderForm() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("size", Map.of("type", "string", "title", "Size", "enum", SIZES));
        fields.put("milk", Map.of("type", "string", "title", "Milk", "enum", MILKS));
        return Map.of(
                "type", "object",
                "properties", fields,
                "required", List.of("size", "milk"));
    }
}
