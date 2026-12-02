package com.aeroconnect.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PasswordUtil - BCrypt password hashing and verification.
 */
class PasswordUtilTest {

    @Test
    void testHashPasswordReturnsValidBCryptHash() {
        String password = "TestPass@123";
        String hash = PasswordUtil.hash(password);
        
        assertNotNull(hash, "Hash should not be null");
        assertTrue(hash.startsWith("$2a$"), "Hash should start with BCrypt prefix $2a$");
        assertTrue(hash.length() == 60, "BCrypt hash should be 60 characters");
    }

    @Test
    void testVerifyPasswordWithCorrectPassword() {
        String password = "SecurePass@456";
        String hash = PasswordUtil.hash(password);
        
        assertTrue(PasswordUtil.verify(password, hash), 
                   "Verification should succeed with correct password");
    }

    @Test
    void testVerifyPasswordWithIncorrectPassword() {
        String password = "SecurePass@456";
        String hash = PasswordUtil.hash(password);
        
        assertFalse(PasswordUtil.verify("WrongPassword", hash), 
                    "Verification should fail with incorrect password");
    }

    @Test
    void testHashPasswordProducesDifferentHashesForSamePassword() {
        String password = "SamePassword@789";
        String hash1 = PasswordUtil.hash(password);
        String hash2 = PasswordUtil.hash(password);
        
        assertNotEquals(hash1, hash2, 
                        "Same password should produce different hashes due to random salt");
        
        // But both should verify correctly
        assertTrue(PasswordUtil.verify(password, hash1));
        assertTrue(PasswordUtil.verify(password, hash2));
    }

    @Test
    void testPasswordWithSpecialCharacters() {
        String password = "P@$$w0rd!";
        String hash = PasswordUtil.hash(password);
        
        assertTrue(PasswordUtil.verify(password, hash), 
                   "Should handle passwords with special characters");
    }

    @Test
    void testLongPassword() {
        // BCrypt has a maximum password length of 72 bytes
        // Test with valid long password (under limit)
        String longPassword = "A@bcdef1" + "A".repeat(60);  // 68 characters total, under 72 byte limit
        String hash = PasswordUtil.hash(longPassword);
        
        assertTrue(PasswordUtil.verify(longPassword, hash), 
                   "Should handle long passwords under 72 bytes");
    }

    @Test
    void testCaseSensitivity() {
        String password = "CaseSensitive@123";
        String hash = PasswordUtil.hash(password);
        
        assertTrue(PasswordUtil.verify("CaseSensitive@123", hash), 
                   "Should match exact case");
        assertFalse(PasswordUtil.verify("casesensitive@123", hash), 
                    "Should not match different case");
        assertFalse(PasswordUtil.verify("CASESENSITIVE@123", hash), 
                    "Should not match different case");
    }
}
