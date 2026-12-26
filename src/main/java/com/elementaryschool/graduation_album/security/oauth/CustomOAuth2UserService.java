package com.elementaryschool.graduation_album.security.oauth;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.service.UserService;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserService userService;

    public CustomOAuth2UserService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = super.loadUser(userRequest);
        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        return processOAuth2User(registrationId, oauth2User.getAttributes());
    }

    OAuth2User processGoogleUser(Map<String, Object> attributes) {
        return processOAuth2User("google", attributes);
    }

    OAuth2User processOAuth2User(String registrationId, Map<String, Object> attributes) {
        OAuthProvider provider = provider(registrationId);
        OAuth2UserInfo userInfo = OAuth2UserInfoFactory.create(registrationId, attributes);
        String providerId = userInfo.getProviderId();
        if (providerId == null || providerId.isBlank()) {
            throw authenticationException("Missing OAuth user identifier for provider: " + registrationId);
        }

        User user = userService.findOrCreateOAuthUser(
                provider,
                providerId.trim(),
                userInfo.getEmail(),
                userInfo.getName(),
                userInfo.getProfileImageUrl()
        );

        Map<String, Object> normalizedAttributes = new LinkedHashMap<>(attributes);
        normalizedAttributes.put("provider", provider.name());
        normalizedAttributes.put("providerId", providerId.trim());
        putIfPresent(normalizedAttributes, "email", userInfo.getEmail());
        putIfPresent(normalizedAttributes, "name", userInfo.getName());
        putIfPresent(normalizedAttributes, "profileImageUrl", userInfo.getProfileImageUrl());

        return new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())),
                normalizedAttributes,
                "providerId"
        );
    }

    private OAuthProvider provider(String registrationId) {
        if (registrationId == null) {
            throw authenticationException("OAuth provider is missing");
        }
        return switch (registrationId.trim().toLowerCase(Locale.ROOT)) {
            case "google" -> OAuthProvider.GOOGLE;
            case "kakao" -> OAuthProvider.KAKAO;
            case "naver" -> OAuthProvider.NAVER;
            default -> throw authenticationException("Unsupported OAuth provider: " + registrationId);
        };
    }

    private void putIfPresent(Map<String, Object> attributes, String key, String value) {
        if (value != null) {
            attributes.put(key, value);
        }
    }

    private OAuth2AuthenticationException authenticationException(String description) {
        return new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info"), description);
    }
}
