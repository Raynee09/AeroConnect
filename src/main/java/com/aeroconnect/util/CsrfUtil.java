package com.aeroconnect.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * CsrfUtil — generates and validates per-session CSRF tokens.
 *
 * Usage in JSP (add to every state-changing form):
 *   <input type="hidden" name="_csrf" value="${sessionScope._csrfToken}">
 *
 * The CsrfFilter validates this automatically on every POST that is NOT
 * in the excluded-path list (login, register).
 */
public final class CsrfUtil {

    public static final String SESSION_ATTR = "_csrfToken";
    public static final String PARAM_NAME   = "_csrf";

    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfUtil() {}

    /**
     * Returns the CSRF token for the current session, creating one if absent.
     */
    public static String getOrCreate(HttpSession session) {
        String token = (String) session.getAttribute(SESSION_ATTR);
        if (token == null) {
            byte[] bytes = new byte[24];
            RANDOM.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute(SESSION_ATTR, token);
        }
        return token;
    }

    /**
     * Returns true if the submitted token matches the session token.
     */
    public static boolean isValid(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) return false;
        String sessionToken = (String) session.getAttribute(SESSION_ATTR);
        String submitted    = req.getParameter(PARAM_NAME);
        return sessionToken != null && sessionToken.equals(submitted);
    }
}
