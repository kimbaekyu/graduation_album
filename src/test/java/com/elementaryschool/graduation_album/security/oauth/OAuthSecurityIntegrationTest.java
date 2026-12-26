package com.elementaryschool.graduation_album.security.oauth;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OAuthSecurityIntegrationTest {

    @Autowired private CustomOAuth2UserService customOAuth2UserService;
    @Autowired private UserRepository userRepository;
    @Autowired private MockMvc mockMvc;

    @AfterEach
    void tearDown() {
        userRepository.deleteAll();
    }

    @Test
    void 세_OAuth_공급자는_USER로_저장되고_프로필은_접근하지만_관리자는_접근하지_못한다() throws Exception {
        List<OAuthCase> cases = List.of(
                new OAuthCase("google", OAuthProvider.GOOGLE, "shared-id", "구글 사용자", Map.of(
                        "sub", "shared-id", "email", "google@example.test", "name", "구글 사용자")),
                new OAuthCase("kakao", OAuthProvider.KAKAO, "shared-id", "카카오 사용자", Map.of(
                        "id", "shared-id", "kakao_account", Map.of(
                                "email", "kakao@example.test",
                                "profile", Map.of("nickname", "카카오 사용자")))),
                new OAuthCase("naver", OAuthProvider.NAVER, "shared-id", "네이버 사용자", Map.of(
                        "response", Map.of(
                                "id", "shared-id", "email", "naver@example.test", "name", "네이버 사용자")))
        );

        for (OAuthCase oauthCase : cases) {
            OAuth2User principal = customOAuth2UserService.processOAuth2User(
                    oauthCase.registrationId(), oauthCase.attributes());

            User saved = userRepository.findByProviderAndProviderId(oauthCase.provider(), oauthCase.providerId())
                    .orElseThrow();
            assertThat(saved.getName()).isEqualTo(oauthCase.name());
            assertThat(principal.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");

            mockMvc.perform(get("/profile").with(oauth2Login().oauth2User(principal)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString(oauthCase.name())));
            mockMvc.perform(get("/admin").with(oauth2Login().oauth2User(principal)))
                    .andExpect(status().isForbidden());
        }

        assertThat(userRepository.count()).isEqualTo(3);
    }

    @Test
    void 인증되지_않은_사용자는_보호된_페이지로_들어갈_수_없다() throws Exception {
        mockMvc.perform(get("/profile")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/invite")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/classes/1")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
    }

    private record OAuthCase(
            String registrationId,
            OAuthProvider provider,
            String providerId,
            String name,
            Map<String, Object> attributes) {
    }
}
