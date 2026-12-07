package org.example;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

/**
 * Lets only a signed-in merchant reach the merchant pages or change shops. Which shops a
 * merchant may touch is checked by ShopService; this filter only checks who is asking.
 * Runs before InterfaceModeFilter, so a refused visit to /merchant never turns on merchant mode.
 */
@Component
@Order(0)
public class MerchantAccessFilter extends OncePerRequestFilter {
    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // The URI, not getServletPath(), which some servlet setups (and MockMvc) leave empty.
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean merchantPage = path.equals("/merchant") || path.startsWith("/merchant/");
        boolean shopWrite = (path.equals("/shops") || path.startsWith("/shops/"))
                && !READ_METHODS.contains(request.getMethod());
        if (!merchantPage && !shopWrite) {
            chain.doFilter(request, response);
            return;
        }

        Optional<CurrentUser> user = CurrentUser.from(request.getSession(false));
        if (user.isEmpty()) {
            if ("GET".equals(request.getMethod()) && merchantPage) {
                response.sendRedirect(request.getContextPath() + "/login");
            } else {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Log in as a merchant first.");
            }
            return;
        }
        if (!user.get().isMerchant()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Only merchant accounts can manage shops.");
            return;
        }
        chain.doFilter(request, response);
    }
}
