package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CharacterFrequencyTest {

    @Test
    void testExactMatch() {
        assertEquals(1.0,
                CharacterFrequency.similarity("nike", "nike"));
    }

    @Test
    void testCaseInsensitive() {
        assertEquals(1.0,
                CharacterFrequency.similarity("NIKE", "nike"));
    }

    @Test
    void testMissingCharacter() {
        assertEquals(0.75,
                CharacterFrequency.similarity("nke", "nike"));
    }

    @Test
    void testExtraCharacter() {
        assertEquals(6.0 / 7.0,
                CharacterFrequency.similarity("adiddas", "adidas"),
                0.0001);
    }

    @Test
    void testSwappedCharacters() {
        assertEquals(1.0,
                CharacterFrequency.similarity("nkie", "nike"));
    }

    @Test
    void testIncorrectCharacter() {
        assertEquals(0.75,
                CharacterFrequency.similarity("mike", "nike"));
    }

    @Test
    void testRepeatedCharacters() {
        assertEquals(0.6,
                CharacterFrequency.similarity("apple", "apppp"),
                0.0001);
    }

    @Test
    void testUnrelatedStrings() {
        assertEquals(0.0,
                CharacterFrequency.similarity("abcd", "wxyz"));
    }

    @Test
    void testLengthFiltering() {
        assertEquals(0.0,
                CharacterFrequency.similarity("nike", "electronics"));
    }

    @Test
    void testEmptyStrings() {
        assertEquals(1.0,
                CharacterFrequency.similarity("", ""));

        assertEquals(0.0,
                CharacterFrequency.similarity("", "nike"));
    }
}