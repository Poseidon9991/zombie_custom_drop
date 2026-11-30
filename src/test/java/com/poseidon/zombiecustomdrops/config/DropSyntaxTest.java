package com.poseidon.zombiecustomdrops.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class DropSyntaxTest {

    @Test
    void separatorIgnoresSemicolonInsideDoubleQuotedNbtString() {
        String entry = "minecraft:potion{display:{Name:\"a;b\"}};0.1";

        int separator = DropSyntax.indexOfTopLevel(entry, ';');

        assertEquals("minecraft:potion{display:{Name:\"a;b\"}}", entry.substring(0, separator));
    }

    @Test
    void separatorIgnoresSemicolonInsideSingleQuotedNbtString() {
        String entry = "minecraft:potion{display:{Name:'a;b'}};0.1";

        int separator = DropSyntax.indexOfTopLevel(entry, ';');

        assertEquals("minecraft:potion{display:{Name:'a;b'}}", entry.substring(0, separator));
    }

    @Test
    void separatorIgnoresSemicolonInsideNbtIntArray() {
        String entry = "minecraft:stick{AttributeModifiers:[{UUID:[I;1,2,3,4]}]};0.1";

        int separator = DropSyntax.indexOfTopLevel(entry, ';');

        assertEquals("minecraft:stick{AttributeModifiers:[{UUID:[I;1,2,3,4]}]}", entry.substring(0, separator));
    }

    @Test
    void separatorIgnoresSemicolonInsideComponentString() {
        String entry = "minecraft:paper[custom_name='{\"text\":\"a;b\"}'];0.1";

        int separator = DropSyntax.indexOfTopLevel(entry, ';');

        assertEquals("minecraft:paper[custom_name='{\"text\":\"a;b\"}']", entry.substring(0, separator));
    }

    @Test
    void separatorIgnoresEscapedQuotes() {
        String entry = "minecraft:paper[custom_name=\"a\\\";b\\\"\"];0.1";

        int separator = DropSyntax.indexOfTopLevel(entry, ';');

        assertEquals("minecraft:paper[custom_name=\"a\\\";b\\\"\"]", entry.substring(0, separator));
    }

    @Test
    void rollAcceptsChanceOnly() {
        DropSyntax.Roll roll = DropSyntax.parseRoll("0.25");

        assertNotNull(roll);
        assertEquals(0.25f, roll.chance());
        assertEquals(1, roll.min());
        assertEquals(1, roll.max());
    }

    @Test
    void rollRejectsTrailingEmptyField() {
        assertNull(DropSyntax.parseRoll("0.25;"));
    }

    @Test
    void rollRejectsNaNChance() {
        assertNull(DropSyntax.parseRoll("NaN"));
    }
}
