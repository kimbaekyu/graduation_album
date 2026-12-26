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
class NaverOAuth2UserPersistenceTest {

    @Autowired
    private CustomOAuth2UserService customOAuth2UserService;

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void tearDown() {
        userRepository.deleteAll();
    }

    @Test
    void Naver_사용자_정보를_NAVER_provider로_저장한다() {
        OAuth2User principal = customOAuth2UserService.processOAuth2User("naver", Map.of(
                "response", Map.of(
                        "id", "naver-persist-id",
                        "email", "naver-persist@example.com",
                        "name", "저장 테스트",
                        "profile_image", "https://img.test/naver-persist.jpg"
                )
        ));

        User savedUser = userRepository.findByProviderAndProviderId(OAuthProvider.NAVER, "naver-persist-id")
                .orElseThrow();

        assertThat(savedUser.getName()).isEqualTo("저장 테스트");
        assertThat(savedUser.getEmail()).isEqualTo("naver-persist@example.com");
        assertThat(savedUser.getProfileImageUrl()).isEqualTo("https://img.test/naver-persist.jpg");
        assertThat((String) principal.getAttribute("provider")).isEqualTo("NAVER");
        assertThat(principal.getName()).isEqualTo("naver-persist-id");
    }
}
