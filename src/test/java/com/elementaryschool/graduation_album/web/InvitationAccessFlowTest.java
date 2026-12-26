package com.elementaryschool.graduation_album.web;

import com.elementaryschool.graduation_album.domain.AlbumAccess;
import com.elementaryschool.graduation_album.domain.Classroom;
import com.elementaryschool.graduation_album.domain.Invitation;
import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.repository.AlbumAccessRepository;
import com.elementaryschool.graduation_album.repository.ClassroomRepository;
import com.elementaryschool.graduation_album.repository.InvitationRepository;
import com.elementaryschool.graduation_album.repository.UserRepository;
import com.elementaryschool.graduation_album.service.InvitationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@SpringBootTest
@AutoConfigureMockMvc
class InvitationAccessFlowTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private InvitationService invitationService;
    @Autowired private InvitationRepository invitationRepository;
    @Autowired private AlbumAccessRepository albumAccessRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ClassroomRepository classroomRepository;

    private Classroom classroom;
    private User firstUser;

    @BeforeEach
    void setUp() {
        classroom = new Classroom();
        classroom.setClassNum(91);
        classroom.setHomeroomTeacher("초대코드 테스트 교사");
        classroom = classroomRepository.save(classroom);
        firstUser = userRepository.save(User.createOAuthUser(
                OAuthProvider.GOOGLE, "invite-google-1", "invite1@example.test", "초대 사용자", null));
    }

    @AfterEach
    void tearDown() {
        albumAccessRepository.deleteAll();
        invitationRepository.deleteAll();
        userRepository.deleteAll();
        classroomRepository.deleteAll();
    }

    @Test
    void 유효한_초대코드를_등록한_OAuth_사용자만_반_앨범에_접근한다() throws Exception {
        Invitation invitation = invitationService.createInvitation(91, 2, null);

        mockMvc.perform(get("/classes/91").with(firstOAuthUser()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/invite").param("code", invitation.getCode())
                        .with(firstOAuthUser()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/invite"));

        assertThat(albumAccessRepository.existsByUser_IdAndClassroom_ClassNum(firstUser.getId(), 91)).isTrue();
        assertThat(invitationRepository.findById(invitation.getId()).orElseThrow().getUsedCount()).isEqualTo(1);

        mockMvc.perform(get("/classes/91").with(firstOAuthUser()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("91반")));
    }

    @Test
    void 최대_사용_횟수를_초과하거나_같은_사용자가_재등록할_수_없다() {
        Invitation invitation = invitationService.createInvitation(91, 1, null);
        AlbumAccess access = invitationService.redeem(invitation.getCode(), OAuthProvider.GOOGLE, "invite-google-1");
        assertThat(access.getClassroom().getClassNum()).isEqualTo(91);

        assertThatThrownBy(() -> invitationService.redeem(invitation.getCode(), OAuthProvider.GOOGLE, "invite-google-1"))
                .isInstanceOf(IllegalStateException.class);

        User secondUser = userRepository.save(User.createOAuthUser(
                OAuthProvider.KAKAO, "invite-kakao-2", null, "두번째 사용자", null));
        assertThatThrownBy(() -> invitationService.redeem(invitation.getCode(), OAuthProvider.KAKAO, "invite-kakao-2"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(invitationRepository.findById(invitation.getId()).orElseThrow().getUsedCount()).isEqualTo(1);
    }

    @Test
    void 비로그인_사용자는_초대_코드_페이지로_직접_접근할_수_없다() throws Exception {
        mockMvc.perform(get("/invite"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/?auth=required"));
    }

    @Test
    void 관리자는_초대_코드_관리_화면을_열고_앨범을_바로_볼_수_있다() throws Exception {
        mockMvc.perform(get("/admin/invitations").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("초대 코드 관리")));
        mockMvc.perform(get("/classes/91").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void 관리자는_초대코드_QR을_발급하고_코드가_등록화면에_미리_채워진다() throws Exception {
        Invitation invitation = invitationService.createInvitation(91, null, null);

        mockMvc.perform(get("/admin/invitations/" + invitation.getCode() + "/qr")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/png"))
                .andExpect(result -> assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty());

        mockMvc.perform(get("/invite").param("code", invitation.getCode()).with(firstOAuthUser()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"" + invitation.getCode() + "\"")));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor firstOAuthUser() {
        return oauth2Login().authorities(new SimpleGrantedAuthority("ROLE_USER")).attributes(attributes -> {
            attributes.put("provider", "GOOGLE");
            attributes.put("providerId", "invite-google-1");
            attributes.put("sub", "invite-google-1");
            attributes.put("name", "초대 사용자");
        });
    }
}
