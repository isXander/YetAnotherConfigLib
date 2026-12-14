package dev.isxander.yacl3.gui.utils;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemRegistryHelperTest {
    @Test
    @EnabledIfSystemProperty(named = "yacl.test.loader", matches = "fabric")
    void findsItemIdentifiersBeforeComponentsAreBound() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        var matches = ItemRegistryHelper.getMatchingItemIdentifiers("apple")
                .map(Object::toString).toList();
        assertTrue(matches.contains("minecraft:apple"));
        assertTrue(matches.contains("minecraft:golden_apple"));
    }
}
