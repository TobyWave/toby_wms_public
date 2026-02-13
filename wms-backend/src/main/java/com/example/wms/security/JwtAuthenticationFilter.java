package com.example.wms.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private UserDetailsService userDetailsService;

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader(AUTHORIZATION_HEADER);
        logger.info("Authorization header: " + (authHeader != null ? (authHeader.length() > 30 ? authHeader.substring(0, 30) + "..." : authHeader) : "null"));

        String token = extractTokenFromRequest(request);

        if (StringUtils.hasText(token)) {
            String tokenPreview = token.length() > 20 ? token.substring(0, 20) + "..." : token;
            logger.info("JWT Token found: " + tokenPreview);

            try {
                boolean valid = jwtUtils.validateToken(token);
                logger.info("JWT Token valid: " + valid);

                if (valid) {
                    String username = jwtUtils.getUsernameFromToken(token);
                    logger.info("Username from token: " + username);

                    if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                        logger.info("UserDetails loaded: " + (userDetails != null));

                        if (userDetails != null && userDetails.getUsername().equals(username)) {
                            UsernamePasswordAuthenticationToken authentication =
                                    new UsernamePasswordAuthenticationToken(
                                            userDetails,
                                            null,
                                            userDetails.getAuthorities()
                                    );
                            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                            logger.info("Authentication set successfully for user: " + username);
                        }
                    }
                }
            } catch (Exception e) {
                logger.error("无法设置用户认证", e);
            }
        } else {
            logger.debug("No JWT Token found in request");
        }

        filterChain.doFilter(request, response);
    }

    private String extractTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.hasText(bearerToken)) {
            // 如果包含 Bearer 前缀，则去掉前缀
            if (bearerToken.startsWith(BEARER_PREFIX)) {
                return bearerToken.substring(BEARER_PREFIX.length());
            }
            // 如果没有 Bearer 前缀（Swagger 的行为），直接返回 token
            return bearerToken;
        }
        return null;
    }
}