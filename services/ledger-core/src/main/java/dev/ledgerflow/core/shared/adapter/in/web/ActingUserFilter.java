package dev.ledgerflow.core.shared.adapter.in.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Puts the optional {@code X-User-Id} header (the Laravel user on whose behalf the call is made) in the log context.
 * It is informational only, never used for authorization; anything but a numeric id is ignored.
 */
public class ActingUserFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-User-Id";
    public static final String MDC_KEY = "userId";

    private static final Pattern USER_ID = Pattern.compile("[0-9]{1,19}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String userId = request.getHeader(HEADER);
        if (userId == null || !USER_ID.matcher(userId).matches()) {
            chain.doFilter(request, response);
            return;
        }
        try (MDC.MDCCloseable ignored = MDC.putCloseable(MDC_KEY, userId)) {
            chain.doFilter(request, response);
        }
    }
}
