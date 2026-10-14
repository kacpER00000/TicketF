package org.ticketf_backend.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.model.Role;
import org.ticketf_backend.model.User;
import org.ticketf_backend.repository.RoleRepository;
import org.ticketf_backend.service.CookieService;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.service.UserService;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {
    private final UserService userService;
    private final JwtService jwtService;
    private final RoleRepository roleRepository;
    private final CookieService cookieService;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        try {
            OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
            DefaultOAuth2User oAuth2User = (DefaultOAuth2User) token.getPrincipal();
            String email = oAuth2User.getAttribute("email");
            log.info("OAuth2 login successful for email: {}", email);
            if (email == null || email.isBlank()) {
                log.warn("OAuth2 login failed: Email not provided by provider");
                throw new BadCredentialsException("Email not provided");
            }
            User user = userService.getUserByEmail(email);
            if (user == null) {
                log.info("Creating new user account for OAuth2 user: {}", email);
                user = new User();
                user.setEmail(email);
                user.setFirstName(oAuth2User.getAttribute("given_name"));
                user.setLastName(oAuth2User.getAttribute("family_name"));
                user.setPassword(UUID.randomUUID().toString());
                Role userRole = roleRepository.findByName("ROLE_USER")
                        .orElseThrow(() -> new IllegalStateException("Critical Error: Role 'user' not found in database dictionary."));
                user.addRole(userRole);
                user = userService.saveUser(user);
            }
            CustomUserDetails userDetails = new CustomUserDetails(user);
            Map<String,Object> extraClaims = Map.of("userId", user.getUserId());
            String jwt = jwtService.generateToken(extraClaims, userDetails);
            ResponseCookie cookie = cookieService.createCookie(jwt, 3600);
            response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
            String redirectUrl = "http://localhost:3000/oauth2/redirect";
            log.info("Redirecting OAuth2 authenticated user {} to frontend", email);
            response.sendRedirect(redirectUrl);
        } catch (Exception e) {
            log.error("Error handling OAuth2 success", e);
            String errorMsg = URLEncoder.encode("Failed to create user: " + e.getMessage(), StandardCharsets.UTF_8);
            response.sendRedirect("http://localhost:3000"  + "?message=" + errorMsg);
        }
    }
}
