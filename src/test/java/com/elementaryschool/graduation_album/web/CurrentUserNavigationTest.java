package com.elementaryschool.graduation_album.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CurrentUserNavigationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void 비로그인_헤더에는_통합_로그인과_관리자_버튼이_보인다() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("로그인 방법 선택")))
                .andExpect(content().string(containsString("/oauth2/authorization/google")))
                .andExpect(content().string(containsString("/oauth2/authorization/kakao")))
                .andExpect(content().string(containsString("/oauth2/authorization/naver")))
                .andExpect(content().string(containsString("관리자")));
    }

    @Test
    void Google_로그인_헤더에는_프로필과_닉네임을_보이고_관리자_버튼은_숨긴다() throws Exception {
        mockMvc.perform(get("/").with(oauth2Login().attributes(attributes -> {
                    attributes.put("sub", "google-user-1");
                    attributes.put("name", "졸업앨범 사용자");
                })))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("졸업앨범 사용자")))
                .andExpect(content().string(containsString("내 사진 설정")))
                .andExpect(content().string(containsString("/logout")))
                .andExpect(content().string(not(containsString(">관리자<"))));
    }
}
