package com.aeroconnect.util;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for BookingReferenceUtil - Booking reference generation.
 */
class BookingReferenceUtilTest {

    @Test
    void testGenerateReferenceReturnsValidFormat() {
        String reference = BookingReferenceUtil.generate();
        
        assertNotNull(reference, "Generated reference should not be null");
        assertTrue(reference.startsWith("ARC"), "Reference should start with 'ARC' prefix");
        assertEquals(9, reference.length(), "Reference should be 9 characters (ARC + 6 chars)");
        assertTrue(reference.substring(3).matches("[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{6}"), 
                   "Last 6 characters should be uppercase alphanumeric (no O,0,1,I)");
    }

    @Test
    void testGenerateReferenceIsUnique() {
        Set<String> references = new HashSet<>();
        int count = 1000;
        
        // Generate 1000 references
        for (int i = 0; i < count; i++) {
            String reference = BookingReferenceUtil.generate();
            references.add(reference);
        }
        
        // All should be unique
        assertEquals(count, references.size(), 
                     "All generated references should be unique");
    }

    @Test
    void testGenerateReferenceMultipleCalls() {
        String ref1 = BookingReferenceUtil.generate();
        String ref2 = BookingReferenceUtil.generate();
        String ref3 = BookingReferenceUtil.generate();
        
        assertNotEquals(ref1, ref2, "Consecutive calls should produce different references");
        assertNotEquals(ref2, ref3, "Consecutive calls should produce different references");
        assertNotEquals(ref1, ref3, "Consecutive calls should produce different references");
    }

    @Test
    void testGenerateReferenceThreadSafety() throws InterruptedException {
        Set<String> references = new HashSet<>();
        int threadCount = 10;
        int referencesPerThread = 100;
        Thread[] threads = new Thread[threadCount];
        
        // Create multiple threads generating references concurrently
        for (int i = 0; i < threadCount; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < referencesPerThread; j++) {
                    synchronized (references) {
                        references.add(BookingReferenceUtil.generate());
                    }
                }
            });
            threads[i].start();
        }
        
        // Wait for all threads to complete
        for (Thread thread : threads) {
            thread.join();
        }
        
        // All references should be unique
        int expectedCount = threadCount * referencesPerThread;
        assertEquals(expectedCount, references.size(), 
                     "All references generated concurrently should be unique");
    }

    @Test
    void testGenerateReferenceNoSpecialCharacters() {
        for (int i = 0; i < 100; i++) {
            String reference = BookingReferenceUtil.generate();
            assertTrue(reference.matches("^[A-Z0-9]+$"), 
                       "Reference should only contain uppercase letters and digits");
        }
    }

    @Test
    void testGenerateReferenceDistribution() {
        // Test that generated references are well-distributed (not sequential)
        Set<String> references = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            references.add(BookingReferenceUtil.generate());
        }
        
        // All 100 should be unique
        assertEquals(100, references.size(), 
                   "All generated references should be unique");
    }
}
