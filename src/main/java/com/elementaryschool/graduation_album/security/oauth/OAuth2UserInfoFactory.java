package com.elementaryschool.graduation_album.security.oauth;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

import java.util.Locale;
import java.util.Map;

public final class OAuth2UserInfoFactory {

    private OAuth2UserInfoFactory() {
    }

    public static OAuth2UserInfo create(String registrationId, Map<String, Object> attributes) {
        if (registrationId == null) {
            throw unsupportedProvider("null");
        }

        return switch (registrationId.trim().toLowerCase(Locale.ROOT)) {
            case "google" -> new GoogleOAuth2UserInfo(attributes);
            case "kakao" -> new KakaoOAuth2UserInfo(attributes);
            case "naver" -> new NaverOAuth2UserInfo(attributes);
            default -> throw unsupportedProvider(registrationId);
        };
    }

    private static OAuth2AuthenticationException unsupportedProvider(String registrationId) {
        return new OAuth2AuthenticationException(
                new OAuth2Error("unsupported_provider"),
                "Unsupported OAuth provider: " + registrationId
        );
    }
}
