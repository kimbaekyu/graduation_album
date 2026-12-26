package com.elementaryschool.graduation_album.security.oauth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class KakaoOAuth2LoginTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void Kakao_인증_시작_URL은_Kakao_동의_화면으로_리다이렉트한다() throws Exception {
        mockMvc.perform(get("/oauth2/authorization/kakao"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("kauth.kakao.com/oauth/authorize")))
                .andExpect(header().string("Location", containsString("client_id=test-kakao-rest-api-key")))
                .andExpect(header().string("Location", containsString("profile_nickname")))
                .andExpect(header().string("Location", containsString("profile_image")));
    }
}
