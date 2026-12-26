package com.elementaryschool.graduation_album.security.oauth;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OAuth2UserInfoAdapterTest {

    @Test
    void Google_응답을_공통_형식으로_읽는다() {
        OAuth2UserInfo info = OAuth2UserInfoFactory.create("google", Map.of(
                "sub", "google-1",
                "email", "google@example.com",
                "name", "구글 사용자",
                "picture", "https://img.test/google.jpg"
        ));

        assertThat(info).isInstanceOf(GoogleOAuth2UserInfo.class);
        assertThat(info.getProviderId()).isEqualTo("google-1");
        assertThat(info.getEmail()).isEqualTo("google@example.com");
        assertThat(info.getName()).isEqualTo("구글 사용자");
        assertThat(info.getProfileImageUrl()).isEqualTo("https://img.test/google.jpg");
    }

    @Test
    void Kakao_중첩_응답을_공통_형식으로_읽는다() {
        OAuth2UserInfo info = OAuth2UserInfoFactory.create("kakao", Map.of(
                "id", 123456L,
                "kakao_account", Map.of(
                        "email", "kakao@example.com",
                        "profile", Map.of(
                                "nickname", "카카오 사용자",
                                "profile_image_url", "https://img.test/kakao.jpg"
                        )
                )
        ));

        assertThat(info).isInstanceOf(KakaoOAuth2UserInfo.class);
        assertThat(info.getProviderId()).isEqualTo("123456");
        assertThat(info.getEmail()).isEqualTo("kakao@example.com");
        assertThat(info.getName()).isEqualTo("카카오 사용자");
        assertThat(info.getProfileImageUrl()).isEqualTo("https://img.test/kakao.jpg");
    }

    @Test
    void Kakao_구형_properties_응답도_fallback으로_읽는다() {
        OAuth2UserInfo info = OAuth2UserInfoFactory.create("kakao", Map.of(
                "id", "legacy-kakao-id",
                "properties", Map.of(
                        "nickname", "구형 카카오 사용자",
                        "profile_image", "https://img.test/legacy-kakao.jpg"
                )
        ));

        assertThat(info.getProviderId()).isEqualTo("legacy-kakao-id");
        assertThat(info.getName()).isEqualTo("구형 카카오 사용자");
        assertThat(info.getProfileImageUrl()).isEqualTo("https://img.test/legacy-kakao.jpg");
        assertThat(info.getEmail()).isNull();
    }

    @Test
    void Naver_response_응답을_공통_형식으로_읽는다() {
        OAuth2UserInfo info = OAuth2UserInfoFactory.create("naver", Map.of(
                "response", Map.of(
                        "id", "naver-1",
                        "email", "naver@example.com",
                        "name", "네이버 사용자",
                        "profile_image", "https://img.test/naver.jpg"
                )
        ));

        assertThat(info).isInstanceOf(NaverOAuth2UserInfo.class);
        assertThat(info.getProviderId()).isEqualTo("naver-1");
        assertThat(info.getEmail()).isEqualTo("naver@example.com");
        assertThat(info.getName()).isEqualTo("네이버 사용자");
        assertThat(info.getProfileImageUrl()).isEqualTo("https://img.test/naver.jpg");
    }

    @Test
    void Naver_name이_없으면_nickname을_이름으로_사용한다() {
        OAuth2UserInfo info = OAuth2UserInfoFactory.create("naver", Map.of(
                "response", Map.of(
                        "id", "naver-minimal",
                        "nickname", "네이버 별명"
                )
        ));

        assertThat(info.getProviderId()).isEqualTo("naver-minimal");
        assertThat(info.getName()).isEqualTo("네이버 별명");
        assertThat(info.getEmail()).isNull();
        assertThat(info.getProfileImageUrl()).isNull();
    }
}
