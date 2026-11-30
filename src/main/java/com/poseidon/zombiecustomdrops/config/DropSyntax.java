package com.poseidon.zombiecustomdrops.config;

final class DropSyntax {

    static int indexOfTopLevel(String text, char target) {
        boolean inString = false;
        char quote = 0;
        int braces = 0;
        int brackets = 0;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (c == '\\') {
                    i++;
                } else if (c == quote) {
                    inString = false;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                inString = true;
                quote = c;
            } else if (c == '{') {
                braces++;
            } else if (c == '}') {
                braces = Math.max(0, braces - 1);
            } else if (c == '[') {
                brackets++;
            } else if (c == ']') {
                brackets = Math.max(0, brackets - 1);
            } else if (c == target && braces == 0 && brackets == 0) {
                return i;
            }
        }
        return -1;
    }

    static Roll parseRoll(String tail) {
        String[] parts = tail.split(";", -1);
        if (parts.length > 3) return null;
        for (String part : parts) {
            if (part.trim().isEmpty()) return null;
        }

        float chance;
        int min = 1;
        int max = 1;
        try {
            chance = Float.parseFloat(parts[0].trim());
            if (!Float.isFinite(chance)) return null;
            if (parts.length >= 3) {
                min = Integer.parseInt(parts[1].trim());
                max = Integer.parseInt(parts[2].trim());
            } else if (parts.length == 2) {
                max = Integer.parseInt(parts[1].trim());
            }
        } catch (NumberFormatException ex) {
            return null;
        }

        chance = Math.max(0f, Math.min(1f, chance));
        if (min < 1) min = 1;
        if (max < min) max = min;
        return new Roll(chance, min, max);
    }

    record Roll(float chance, int min, int max) {}

    private DropSyntax() {}
}
