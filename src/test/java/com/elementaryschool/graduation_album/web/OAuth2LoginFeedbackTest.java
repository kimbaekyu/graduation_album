package com.elementaryschool.graduation_album.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class OAuth2LoginFeedbackTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void OAuth_로그인_성공_안내를_메인에서_보여준다() throws Exception {
        mockMvc.perform(get("/").param("oauth", "success"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("로그인되었습니다.")));
    }

    @Test
    void OAuth_로그인_실패_안내를_메인에서_보여준다() throws Exception {
        mockMvc.perform(get("/").param("oauth", "failed"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("로그인에 실패했습니다.")));
    }

    @Test
    void 보호된_앨범에서_이동한_사용자에게_로그인_필요_안내를_보여준다() throws Exception {
        mockMvc.perform(get("/").param("auth", "required"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("졸업앨범은 로그인 후 볼 수 있습니다.")));
    }
}
