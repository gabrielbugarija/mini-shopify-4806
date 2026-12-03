
package org.example;

import java.util.HashMap;
import java.util.Map;
import java.util.Locale;

public class CharacterFrequency {

    private static final double THRESHOLD = 0.75;

    public static double similarity(String first, String second) {

        first = first.toLowerCase(Locale.ROOT);
        second = second.toLowerCase(Locale.ROOT);

        if (first.equals(second)) {
            return 1.0;
        }

        int maxLength = Math.max(first.length(), second.length());
        int minLength = Math.min(first.length(), second.length());

        if ((double) minLength / maxLength < THRESHOLD) {
            return 0.0;
        }

        Map<Character, Integer> counts = new HashMap<>();

        for (char c : first.toCharArray()) {
            counts.merge(c, 1, Integer::sum);
        }

        int matches = 0;

        for (char c : second.toCharArray()) {
            int count = counts.getOrDefault(c, 0);
            if (count > 0) {
                matches++;
                counts.put(c, count - 1);
            }
        }

        return (double) matches / maxLength;
    }
}
