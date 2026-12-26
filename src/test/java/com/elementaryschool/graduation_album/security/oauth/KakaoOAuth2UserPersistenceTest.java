package com.elementaryschool.graduation_album.security.oauth;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class KakaoOAuth2UserPersistenceTest {

    @Autowired
    private CustomOAuth2UserService customOAuth2UserService;

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void tearDown() {
        userRepository.deleteAll();
    }

    @Test
    void Kakao_사용자_정보를_KAKAO_provider로_저장한다() {
        OAuth2User principal = customOAuth2UserService.processOAuth2User("kakao", Map.of(
                "id", 24680L,
                "kakao_account", Map.of(
                        "email", "kakao-persist@example.com",
                        "profile", Map.of(
                                "nickname", "저장 테스트",
                                "profile_image_url", "https://img.test/kakao-persist.jpg"
                        )
                )
        ));

        User savedUser = userRepository.findByProviderAndProviderId(OAuthProvider.KAKAO, "24680")
                .orElseThrow();

        assertThat(savedUser.getName()).isEqualTo("저장 테스트");
        assertThat(savedUser.getEmail()).isEqualTo("kakao-persist@example.com");
        assertThat(savedUser.getProfileImageUrl()).isEqualTo("https://img.test/kakao-persist.jpg");
        assertThat((String) principal.getAttribute("provider")).isEqualTo("KAKAO");
        assertThat(principal.getName()).isEqualTo("24680");
    }
}
