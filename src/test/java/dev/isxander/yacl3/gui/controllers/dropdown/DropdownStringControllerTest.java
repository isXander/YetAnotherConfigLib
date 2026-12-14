package dev.isxander.yacl3.gui.controllers.dropdown;

import dev.isxander.yacl3.api.Option;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class DropdownStringControllerTest {
    @SuppressWarnings("unchecked")
    private Option<String> option(AtomicReference<String> value) {
        return (Option<String>) Proxy.newProxyInstance(Option.class.getClassLoader(), new Class<?>[]{Option.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "pendingValue" -> value.get();
                    case "requestSet" -> { value.set((String) args[0]); yield null; }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    @Test
    void exactAndFreeValuesArePreserved() {
        var value = new AtomicReference<>("Apple");
        var controller = new DropdownStringController(option(value), List.of("Apple", "Apple Pie"), false, true);
        controller.setFromString("Apple Pie");
        assertEquals("Apple Pie", value.get());
        controller.setFromString("Ap");
        assertEquals("Ap", value.get());
    }

    @Test
    void whitespaceIsNotAnEmptyValue() {
        var value = new AtomicReference<>("Apple");
        var controller = new DropdownStringController(option(value), List.of("Apple"), true, false);
        assertTrue(controller.isValueValid(""));
        assertFalse(controller.isValueValid("   "));
        controller.setFromString("   ");
        assertEquals("Apple", value.get());
    }
}
