package org.example;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleBiFunction;

/** Ranks shop and product results using the score supplied by each service. */
final class FuzzySearch {
    private static final double SIMILARITY_THRESHOLD = 0.75;

    private FuzzySearch() {}

    private record Result<T>(T item, double score) {}

    /**
     * A null or blank query returns all items in their original order. Otherwise the
     * scorer receives a trimmed, lowercase query. Tied scores retain input order.
     */
    static <T> List<T> search(List<T> items, String query, ToDoubleBiFunction<T, String> scorer) {
        if (query == null || query.isBlank()) {
            return items;
        }
        String term = query.trim().toLowerCase(Locale.ROOT);
        return items.stream()
                .map(item -> new Result<>(item, scorer.applyAsDouble(item, term)))
                .filter(result -> result.score() >= SIMILARITY_THRESHOLD)
                .sorted(Comparator.comparingDouble(Result<T>::score).reversed())
                .map(Result::item)
                .toList();
    }

    /**
     * Scores one field against a normalized query. A substring scores 2, above
     * the maximum fuzzy score of 1. Queries shorter than three characters require
     * a substring match. Longer queries can match the whole field or any word in it.
     */
    static double matchScore(String text, String query) {
        if (text == null || text.isBlank()) {
            return 0.0;
        }

        text = text.toLowerCase(Locale.ROOT);

        if (text.contains(query)) {
            return 2.0;
        }

        if (query.length() < 3) {
            return 0.0;
        }

        double score = CharacterFrequency.similarity(text, query);

        for (String word : text.split("[^\\p{L}\\p{N}]+")) {
            if (!word.isEmpty()) {
                score = Math.max(score, CharacterFrequency.similarity(word, query));
            }
            if (score == 1.0) {
                break;
            }
        }
        return score;
    }
}
