package com.aeroconnect.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ValidationUtil - Input validation methods.
 */
class ValidationUtilTest {

    // ==================== Email Validation Tests ====================

    @Test
    void testValidEmails() {
        assertTrue(ValidationUtil.isValidEmail("user@example.com"));
        assertTrue(ValidationUtil.isValidEmail("test.user@example.co.uk"));
        assertTrue(ValidationUtil.isValidEmail("admin@aeroconnect.com"));
        assertTrue(ValidationUtil.isValidEmail("passenger123@test.org"));
        assertTrue(ValidationUtil.isValidEmail("user+tag@example.com"));
    }

    @Test
    void testInvalidEmails() {
        assertFalse(ValidationUtil.isValidEmail(null));
        assertFalse(ValidationUtil.isValidEmail(""));
        assertFalse(ValidationUtil.isValidEmail("   "));
        assertFalse(ValidationUtil.isValidEmail("notanemail"));
        assertFalse(ValidationUtil.isValidEmail("@example.com"));
        assertFalse(ValidationUtil.isValidEmail("user@"));
        assertFalse(ValidationUtil.isValidEmail("user @example.com"));  // space
        assertFalse(ValidationUtil.isValidEmail("user@.com"));
    }

    // ==================== Password Validation Tests ====================

    @Test
    void testValidPasswords() {
        // ValidationUtil requires:
        // - Minimum 8 characters
        // - At least one uppercase
        // - At least one lowercase
        // - At least one digit
        // - At least one special character from @$!%*?&_#
        assertTrue(ValidationUtil.isValidPassword("Pass@123"));
        assertTrue(ValidationUtil.isValidPassword("SecureP@ssw0rd"));
        assertTrue(ValidationUtil.isValidPassword("MyP@ssw0rd!"));
        assertTrue(ValidationUtil.isValidPassword("Admin@123"));
    }

    @Test
    void testInvalidPasswords() {
        assertFalse(ValidationUtil.isValidPassword(null));
        assertFalse(ValidationUtil.isValidPassword(""));
        assertFalse(ValidationUtil.isValidPassword("short"));  // too short
        assertFalse(ValidationUtil.isValidPassword("NoSpecialChar123"));  // no special char
        assertFalse(ValidationUtil.isValidPassword("nouppercas@123"));  // no uppercase
        assertFalse(ValidationUtil.isValidPassword("NOLOWERCASE@123"));  // no lowercase
        assertFalse(ValidationUtil.isValidPassword("NoDigits@@@"));  // no digits
    }

    // ==================== Phone Number Validation Tests ====================

    @Test
    void testValidPhoneNumbers() {
        assertTrue(ValidationUtil.isValidPhone("1234567890"));  // 10 digits
        assertTrue(ValidationUtil.isValidPhone("+1234567890"));  // with country code
        assertTrue(ValidationUtil.isValidPhone("123-456-7890"));  // with dashes
        assertTrue(ValidationUtil.isValidPhone("(123) 456-7890"));  // with parentheses
        assertTrue(ValidationUtil.isValidPhone(null));  // null is considered valid (optional field)
        assertTrue(ValidationUtil.isValidPhone(""));  // blank is considered valid (optional field)
    }

    @Test
    void testInvalidPhoneNumbers() {
        assertFalse(ValidationUtil.isValidPhone("123"));  // too short
        assertFalse(ValidationUtil.isValidPhone("abcdefghij"));  // letters
        assertFalse(ValidationUtil.isValidPhone("123456789012345678901"));  // too long
    }

    // ==================== Passport Validation Tests ====================

    @Test
    void testValidPassports() {
        assertTrue(ValidationUtil.isValidPassport("ABC123"));
        assertTrue(ValidationUtil.isValidPassport("A1234567"));
        assertTrue(ValidationUtil.isValidPassport("ABCD1234"));
        assertTrue(ValidationUtil.isValidPassport(null));  // null is valid (optional)
        assertTrue(ValidationUtil.isValidPassport(""));  // blank is valid (optional)
    }

    @Test
    void testInvalidPassports() {
        assertFalse(ValidationUtil.isValidPassport("ABC"));  // too short (min 6)
        assertFalse(ValidationUtil.isValidPassport("ABCDEFGHIJKLM"));  // too long (max 12)
        // Note: lowercase is accepted as valid because the util auto-converts to uppercase
    }

    // ==================== Sanitization Tests ====================

    @Test
    void testSanitiseInput() {
        assertEquals("Test", ValidationUtil.sanitise("  Test  "));  // trim spaces
        assertNull(ValidationUtil.sanitise(null));  // null returns null
        assertNull(ValidationUtil.sanitise(""));  // empty returns null
        assertNull(ValidationUtil.sanitise("   "));  // blank returns null
        assertEquals("Hello World", ValidationUtil.sanitise(" Hello World "));
    }

    // ==================== isBlank Tests ====================

    @Test
    void testIsBlank() {
        assertTrue(ValidationUtil.isBlank(null));
        assertTrue(ValidationUtil.isBlank(""));
        assertTrue(ValidationUtil.isBlank("   "));
        assertTrue(ValidationUtil.isBlank("\t\n"));
        assertFalse(ValidationUtil.isBlank("text"));
        assertFalse(ValidationUtil.isBlank(" text "));
    }
}
