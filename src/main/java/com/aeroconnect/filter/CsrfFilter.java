package com.aeroconnect.filter;

import com.aeroconnect.util.CsrfUtil;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * CsrfFilter — enforces CSRF token validation on every POST request,
 * except the public auth endpoints (login/register form submissions).
 *
 * Token lifecycle:
 *   - GET requests: ensure a token exists in the session (creates one if absent).
 *   - POST requests on protected paths: reject with 403 if token is absent or mismatched.
 *   - POST on /auth/* (login, register): excluded — no session yet.
 *
 * To add the token to any form, include in the JSP:
 *   <input type="hidden" name="_csrf" value="${sessionScope._csrfToken}">
 *
 * JSON AJAX calls should send it as a form parameter (Content-Type:
 * application/x-www-form-urlencoded) or as an X-CSRF-Token request header.
 */
public class CsrfFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(CsrfFilter.class);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest  req  = (HttpServletRequest)  request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String method = req.getMethod();
        String path   = req.getRequestURI().substring(req.getContextPath().length());

        // ---- GET / HEAD: ensure token exists, then continue ----
        if (!"POST".equalsIgnoreCase(method) && !"PUT".equalsIgnoreCase(method)
                && !"DELETE".equalsIgnoreCase(method)) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                CsrfUtil.getOrCreate(session);  // ensure token is initialised
            }
            chain.doFilter(request, response);
            return;
        }

        // ---- POST exclusions: public auth forms don't have a session yet ----
        if (path.startsWith("/auth/")) {
            chain.doFilter(request, response);
            return;
        }

        // ---- POST on all other paths: validate token ----
        // Also accept via X-CSRF-Token header (for fetch() AJAX calls)
        String headerToken  = req.getHeader("X-CSRF-Token");
        HttpSession session = req.getSession(false);
        String sessionToken = (session != null) ? (String) session.getAttribute(CsrfUtil.SESSION_ATTR) : null;

        boolean valid = false;
        if (sessionToken != null) {
            String submitted = req.getParameter(CsrfUtil.PARAM_NAME);
            valid = sessionToken.equals(submitted) || sessionToken.equals(headerToken);
        }

        if (!valid) {
            log.warn("CSRF token mismatch for {} {} — session={}, submitted={}",
                    method, path,
                    sessionToken != null ? "present" : "absent",
                    req.getParameter(CsrfUtil.PARAM_NAME) != null ? "present" : "absent");
            resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Invalid or missing security token. Please refresh the page and try again.");
            return;
        }

        chain.doFilter(request, response);
    }
}
