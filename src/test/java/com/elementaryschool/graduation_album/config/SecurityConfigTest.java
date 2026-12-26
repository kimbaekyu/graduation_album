package com.elementaryschool.graduation_album.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void 비로그인_사용자는_메인_페이지에_접근할_수_있다() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"));
    }

    @Test
    void 비로그인_사용자는_관리자_페이지에서_로그인_페이지로_이동한다() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/admin/login"));
    }

    @Test
    void 정적_CSS_리소스는_로그인하지_않아도_접근할_수_있다() throws Exception {
        mockMvc.perform(get("/css/site.css"))
                .andExpect(status().isOk());
    }

    @Test
    void ADMIN은_관리자_페이지에_접근할_수_있다() throws Exception {
        mockMvc.perform(get("/admin")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/index"));
    }

    @Test
    void USER는_관리자_페이지에_접근할_수_없다() throws Exception {
        mockMvc.perform(get("/admin")
                        .with(user("user").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void 비로그인_사용자는_프로필_설정에서_통합_로그인_안내로_이동한다() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/?auth=required"));
    }

    @Test
    void 비로그인_사용자는_반과_학생과_미디어에_접근할_수_없다() throws Exception {
        mockMvc.perform(get("/classes/1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/?auth=required"));
        mockMvc.perform(get("/students/1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/?auth=required"));
        mockMvc.perform(get("/media/photo/teachers/1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/?auth=required"));
    }

    @Test
    void OAuth_USER는_보호된_앨범_요청을_Controller까지_전달할_수_있다() throws Exception {
        mockMvc.perform(get("/media/photo/teachers/999999")
                        .with(oauth2Login().authorities(() -> "ROLE_USER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void ADMIN도_보호된_앨범_요청을_Controller까지_전달할_수_있다() throws Exception {
        mockMvc.perform(get("/media/photo/teachers/999999")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }
}
