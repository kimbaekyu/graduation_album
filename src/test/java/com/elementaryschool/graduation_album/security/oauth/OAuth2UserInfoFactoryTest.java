package com.elementaryschool.graduation_album.security.oauth;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OAuth2UserInfoFactoryTest {

    @Test
    void 지원하지_않는_provider는_인증_예외가_발생한다() {
        assertThatThrownBy(() -> OAuth2UserInfoFactory.create("github", Map.of()))
                .isInstanceOf(OAuth2AuthenticationException.class)
                .hasMessageContaining("Unsupported OAuth provider: github");
    }
}
