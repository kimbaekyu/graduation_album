package com.elementaryschool.graduation_album.security.oauth;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.Role;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomOAuth2UserServiceTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private CustomOAuth2UserService customOAuth2UserService;

    @Test
    void Google_신규_로그인_정보로_USER_권한_principal을_생성한다() {
        User savedUser = User.createOAuthUser(
                OAuthProvider.GOOGLE,
                "google-sub-123",
                "user@example.com",
                "홍길동",
                "https://example.com/profile.jpg"
        );
        when(userService.findOrCreateOAuthUser(
                OAuthProvider.GOOGLE,
                "google-sub-123",
                "user@example.com",
                "홍길동",
                "https://example.com/profile.jpg"
        )).thenReturn(savedUser);

        OAuth2User principal = customOAuth2UserService.processGoogleUser(Map.of(
                "sub", "google-sub-123",
                "email", "user@example.com",
                "name", "홍길동",
                "picture", "https://example.com/profile.jpg"
        ));

        assertThat(principal.getName()).isEqualTo("google-sub-123");
        assertThat((String) principal.getAttribute("provider")).isEqualTo("GOOGLE");
        assertThat((String) principal.getAttribute("providerId")).isEqualTo("google-sub-123");
        assertThat(principal.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_USER");
        verify(userService).findOrCreateOAuthUser(
                OAuthProvider.GOOGLE,
                "google-sub-123",
                "user@example.com",
                "홍길동",
                "https://example.com/profile.jpg"
        );
    }

    @Test
    void Google_재로그인은_동일한_provider와_sub로_기존_사용자를_조회한다() {
        User existingUser = User.createOAuthUser(
                OAuthProvider.GOOGLE, "google-sub-123", null, "기존 사용자", null);
        when(userService.findOrCreateOAuthUser(
                OAuthProvider.GOOGLE, "google-sub-123", null, "기존 사용자", null
        )).thenReturn(existingUser);

        customOAuth2UserService.processGoogleUser(Map.of(
                "sub", "google-sub-123",
                "name", "기존 사용자"
        ));

        verify(userService).findOrCreateOAuthUser(
                OAuthProvider.GOOGLE, "google-sub-123", null, "기존 사용자", null
        );
    }

    @Test
    void Google_이메일이_없어도_sub가_있으면_사용자를_처리한다() {
        User savedUser = User.createOAuthUser(
                OAuthProvider.GOOGLE, "google-sub-no-email", null, "이메일 없음", null);
        when(userService.findOrCreateOAuthUser(
                OAuthProvider.GOOGLE, "google-sub-no-email", null, "이메일 없음", null
        )).thenReturn(savedUser);

        OAuth2User principal = customOAuth2UserService.processGoogleUser(Map.of(
                "sub", "google-sub-no-email",
                "name", "이메일 없음"
        ));

        assertThat(principal.getName()).isEqualTo("google-sub-no-email");
        assertThat(principal.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_" + Role.USER.name());
    }

    @Test
    void Google_sub가_없으면_인증_예외가_발생한다() {
        assertThatThrownBy(() -> customOAuth2UserService.processGoogleUser(Map.of(
                "email", "user@example.com",
                "name", "홍길동"
        )))
                .isInstanceOf(OAuth2AuthenticationException.class)
                .hasMessageContaining("Missing OAuth user identifier");
    }

    @Test
    void Kakao_중첩_응답도_공통_사용자_정보로_저장한다() {
        User savedUser = User.createOAuthUser(
                OAuthProvider.KAKAO, "987654", "kakao@example.com", "카카오 사용자", "https://img.test/kakao.jpg");
        when(userService.findOrCreateOAuthUser(
                OAuthProvider.KAKAO, "987654", "kakao@example.com", "카카오 사용자", "https://img.test/kakao.jpg"
        )).thenReturn(savedUser);

        OAuth2User principal = customOAuth2UserService.processOAuth2User("kakao", Map.of(
                "id", 987654L,
                "kakao_account", Map.of(
                        "email", "kakao@example.com",
                        "profile", Map.of(
                                "nickname", "카카오 사용자",
                                "profile_image_url", "https://img.test/kakao.jpg"
                        )
                )
        ));

        assertThat(principal.getName()).isEqualTo("987654");
        assertThat((String) principal.getAttribute("provider")).isEqualTo("KAKAO");
        verify(userService).findOrCreateOAuthUser(
                OAuthProvider.KAKAO, "987654", "kakao@example.com", "카카오 사용자", "https://img.test/kakao.jpg");
    }

    @Test
    void Kakao_이메일과_사진이_없어도_id와_닉네임으로_사용자를_처리한다() {
        User savedUser = User.createOAuthUser(
                OAuthProvider.KAKAO, "13579", null, "선택 정보 없음", null);
        when(userService.findOrCreateOAuthUser(
                OAuthProvider.KAKAO, "13579", null, "선택 정보 없음", null
        )).thenReturn(savedUser);

        OAuth2User principal = customOAuth2UserService.processOAuth2User("kakao", Map.of(
                "id", 13579L,
                "kakao_account", Map.of(
                        "profile", Map.of("nickname", "선택 정보 없음")
                )
        ));

        assertThat(principal.getName()).isEqualTo("13579");
        assertThat(principal.<String>getAttribute("email")).isNull();
        assertThat(principal.<String>getAttribute("profileImageUrl")).isNull();
        verify(userService).findOrCreateOAuthUser(
                OAuthProvider.KAKAO, "13579", null, "선택 정보 없음", null);
    }

    @Test
    void Kakao_id가_없으면_사용자를_저장하지_않고_인증에_실패한다() {
        assertThatThrownBy(() -> customOAuth2UserService.processOAuth2User("kakao", Map.of(
                "kakao_account", Map.of(
                        "profile", Map.of("nickname", "식별자 없음")
                )
        )))
                .isInstanceOf(OAuth2AuthenticationException.class)
                .hasMessageContaining("Missing OAuth user identifier");

        verifyNoInteractions(userService);
    }

    @Test
    void Naver_중첩_응답도_공통_사용자_정보로_저장한다() {
        User savedUser = User.createOAuthUser(
                OAuthProvider.NAVER, "naver-id-123", "naver@example.com", "네이버 사용자", "https://img.test/naver.jpg");
        when(userService.findOrCreateOAuthUser(
                OAuthProvider.NAVER, "naver-id-123", "naver@example.com", "네이버 사용자", "https://img.test/naver.jpg"
        )).thenReturn(savedUser);

        OAuth2User principal = customOAuth2UserService.processOAuth2User("naver", Map.of(
                "response", Map.of(
                        "id", "naver-id-123",
                        "email", "naver@example.com",
                        "name", "네이버 사용자",
                        "profile_image", "https://img.test/naver.jpg"
                )
        ));

        assertThat(principal.getName()).isEqualTo("naver-id-123");
        assertThat((String) principal.getAttribute("provider")).isEqualTo("NAVER");
        verify(userService).findOrCreateOAuthUser(
                OAuthProvider.NAVER, "naver-id-123", "naver@example.com", "네이버 사용자", "https://img.test/naver.jpg");
    }

    @Test
    void Naver_이메일과_사진이_없어도_id와_닉네임으로_사용자를_처리한다() {
        User savedUser = User.createOAuthUser(
                OAuthProvider.NAVER, "naver-id-minimal", null, "네이버 별명", null);
        when(userService.findOrCreateOAuthUser(
                OAuthProvider.NAVER, "naver-id-minimal", null, "네이버 별명", null
        )).thenReturn(savedUser);

        OAuth2User principal = customOAuth2UserService.processOAuth2User("naver", Map.of(
                "response", Map.of(
                        "id", "naver-id-minimal",
                        "nickname", "네이버 별명"
                )
        ));

        assertThat(principal.getName()).isEqualTo("naver-id-minimal");
        assertThat(principal.<String>getAttribute("email")).isNull();
        assertThat(principal.<String>getAttribute("profileImageUrl")).isNull();
        verify(userService).findOrCreateOAuthUser(
                OAuthProvider.NAVER, "naver-id-minimal", null, "네이버 별명", null);
    }

    @Test
    void Naver_response_id가_없으면_사용자를_저장하지_않고_인증에_실패한다() {
        assertThatThrownBy(() -> customOAuth2UserService.processOAuth2User("naver", Map.of(
                "response", Map.of("name", "식별자 없음")
        )))
                .isInstanceOf(OAuth2AuthenticationException.class)
                .hasMessageContaining("Missing OAuth user identifier");

        verifyNoInteractions(userService);
    }

    @Test
    void 지원하지_않는_provider는_인증_예외가_발생한다() {
        assertThatThrownBy(() -> customOAuth2UserService.processOAuth2User("github", Map.of()))
                .isInstanceOf(OAuth2AuthenticationException.class)
                .hasMessageContaining("Unsupported OAuth provider");
    }
}
