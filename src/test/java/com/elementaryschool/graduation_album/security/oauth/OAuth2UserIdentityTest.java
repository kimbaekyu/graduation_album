package com.elementaryschool.graduation_album.security.oauth;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OAuth2UserIdentityTest {

    @Test
    void 정규화된_속성으로_provider와_providerId를_읽는다() {
        DefaultOAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("provider", "KAKAO", "providerId", "kakao-1"),
                "providerId"
        );
        OAuth2AuthenticationToken authentication =
                new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "kakao");

        OAuth2UserIdentity identity = OAuth2UserIdentity.from(authentication);

        assertThat(identity.provider()).isEqualTo(OAuthProvider.KAKAO);
        assertThat(identity.providerId()).isEqualTo("kakao-1");
    }

    @Test
    void 기존_Google_sub_속성도_호환한다() {
        DefaultOAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("sub", "legacy-google-user"),
                "sub"
        );
        OAuth2AuthenticationToken authentication =
                new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "test");

        OAuth2UserIdentity identity = OAuth2UserIdentity.from(authentication);

        assertThat(identity.provider()).isEqualTo(OAuthProvider.GOOGLE);
        assertThat(identity.providerId()).isEqualTo("legacy-google-user");
    }
}
