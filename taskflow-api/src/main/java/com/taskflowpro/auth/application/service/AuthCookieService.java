package com.taskflowpro.auth.application.service;

import com.taskflowpro.shared.config.AppProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// Extraído de AuthController pra ser reaproveitado por qualquer endpoint
// que emita sessão (login direto e, agora, POST /auth/mfa/verify) — antes
// só existia dentro de AuthController como métodos privados.
@Service
@RequiredArgsConstructor
public class AuthCookieService {

    public static final String ACCESS_TOKEN_COOKIE = "access_token";
    public static final String REFRESH_TOKEN_COOKIE = "refresh_token";

    private final AppProperties appProperties;

    public void setAuthCookies(HttpServletResponse response, TokenService.TokenPair tokens) {
        AppProperties.Security.Cookie cookieConfig = appProperties.getSecurity().getCookie();
        int accessTokenMaxAge = appProperties.getJwt().getAccessTokenExpiryMinutes() * 60;
        long refreshTokenMaxAge = appProperties.getJwt().getRefreshTokenExpiryDays() * 86400L;

        Cookie accessCookie = buildCookie(ACCESS_TOKEN_COOKIE, tokens.accessToken(),
            "/", accessTokenMaxAge, cookieConfig);
        Cookie refreshCookie = buildCookie(REFRESH_TOKEN_COOKIE, tokens.refreshToken(),
            "/api/v1/auth/refresh", (int) refreshTokenMaxAge, cookieConfig);

        response.addCookie(accessCookie);
        response.addCookie(refreshCookie);

        String sameSite = cookieConfig.getSameSite();
        String accessHeader = ACCESS_TOKEN_COOKIE + "=" + tokens.accessToken()
            + "; Path=/; HttpOnly; SameSite=" + sameSite
            + (cookieConfig.isSecure() ? "; Secure" : "")
            + "; Max-Age=" + accessTokenMaxAge;
        String refreshHeader = REFRESH_TOKEN_COOKIE + "=" + tokens.refreshToken()
            + "; Path=/api/v1/auth/refresh; HttpOnly; SameSite=" + sameSite
            + (cookieConfig.isSecure() ? "; Secure" : "")
            + "; Max-Age=" + refreshTokenMaxAge;

        response.addHeader("Set-Cookie", accessHeader);
        response.addHeader("Set-Cookie", refreshHeader);
    }

    public void clearAuthCookies(HttpServletResponse response) {
        AppProperties.Security.Cookie cookieConfig = appProperties.getSecurity().getCookie();

        String expiredAccess = ACCESS_TOKEN_COOKIE + "=; Path=/; HttpOnly; SameSite="
            + cookieConfig.getSameSite() + "; Max-Age=0"
            + (cookieConfig.isSecure() ? "; Secure" : "");
        String expiredRefresh = REFRESH_TOKEN_COOKIE + "=; Path=/api/v1/auth/refresh; HttpOnly; SameSite="
            + cookieConfig.getSameSite() + "; Max-Age=0"
            + (cookieConfig.isSecure() ? "; Secure" : "");

        response.addHeader("Set-Cookie", expiredAccess);
        response.addHeader("Set-Cookie", expiredRefresh);
    }

    private Cookie buildCookie(String name, String value, String path,
                               int maxAge, AppProperties.Security.Cookie config) {
        Cookie cookie = new Cookie(name, value);
        cookie.setHttpOnly(true);
        cookie.setSecure(config.isSecure());
        cookie.setPath(path);
        cookie.setMaxAge(maxAge);
        cookie.setDomain(config.getDomain());
        return cookie;
    }
}
