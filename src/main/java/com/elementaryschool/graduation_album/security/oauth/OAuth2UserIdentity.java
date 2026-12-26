package com.elementaryschool.graduation_album.security.oauth;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Locale;

public record OAuth2UserIdentity(OAuthProvider provider, String providerId) {

    public static OAuth2UserIdentity from(OAuth2AuthenticationToken authentication) {
        OAuth2User principal = authentication.getPrincipal();
        String providerId = OAuth2AttributeUtils.text(principal.getAttribute("providerId"));
        String providerName = OAuth2AttributeUtils.text(principal.getAttribute("provider"));

        if (providerName == null) {
            providerName = authentication.getAuthorizedClientRegistrationId();
        }

        OAuthProvider provider = provider(providerName, principal);
        if (providerId == null && provider == OAuthProvider.GOOGLE) {
            providerId = OAuth2AttributeUtils.text(principal.getAttribute("sub"));
        }
        if (providerId == null) {
            throw new IllegalStateException("OAuth user identifier is missing");
        }
        return new OAuth2UserIdentity(provider, providerId);
    }

    private static OAuthProvider provider(String providerName, OAuth2User principal) {
        if (providerName != null) {
            try {
                return OAuthProvider.valueOf(providerName.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // Mock OAuth2 logins and old sessions may not contain normalized attributes.
            }
        }
        if (OAuth2AttributeUtils.text(principal.getAttribute("sub")) != null) {
            return OAuthProvider.GOOGLE;
        }
        throw new IllegalStateException("OAuth provider is missing or unsupported");
    }
}
