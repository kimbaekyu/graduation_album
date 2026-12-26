package com.elementaryschool.graduation_album.web;

import com.elementaryschool.graduation_album.domain.Classroom;
import com.elementaryschool.graduation_album.domain.AlbumAccess;
import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.ProfileApprovalStatus;
import com.elementaryschool.graduation_album.domain.Student;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.repository.ClassroomRepository;
import com.elementaryschool.graduation_album.repository.StudentRepository;
import com.elementaryschool.graduation_album.repository.UserRepository;
import com.elementaryschool.graduation_album.repository.AlbumAccessRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProfileApprovalFlowTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired StudentRepository studentRepository;
    @Autowired ClassroomRepository classroomRepository;
    @Autowired AlbumAccessRepository albumAccessRepository;

    private User account;
    private Student alumnus;

    @BeforeEach
    void setUp() {
        Classroom classroom = new Classroom();
        classroom.setClassNum(94);
        classroom.setHomeroomTeacher("테스트 교사");
        classroom = classroomRepository.save(classroom);

        alumnus = new Student();
        alumnus.setClassroom(classroom);
        alumnus.setName("김백유");
        alumnus.setPersonalPhoto("photos/students/test.jpg");
        alumnus = studentRepository.save(alumnus);

        account = userRepository.save(User.createOAuthUser(
                OAuthProvider.GOOGLE, "google-profile-flow", "google@example.test", "baek yu kim",
                "https://images.example.test/google-profile.jpg"));
        albumAccessRepository.save(AlbumAccess.grant(account, classroom));
    }

    @AfterEach
    void tearDown() {
        albumAccessRepository.deleteAll();
        userRepository.deleteAll();
        studentRepository.deleteAll();
        classroomRepository.deleteAll();
    }

    @Test
    void 영문_Google_이름과_다른_한글_이름으로_신청하고_관리자_승인_후에만_사진을_표시한다() throws Exception {
        mockMvc.perform(get("/profile").param("classNum", "94").param("name", "김백유")
                        .with(googleUser()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("baek yu kim")))
                .andExpect(content().string(containsString("김백유")));

        mockMvc.perform(post("/profile/student")
                        .param("studentId", alumnus.getId().toString())
                        .param("classNum", "94")
                        .param("name", "김백유")
                        .with(googleUser()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));

        assertThat(userRepository.findById(account.getId()).orElseThrow().getProfileApprovalStatus())
                .isEqualTo(ProfileApprovalStatus.PENDING);
        mockMvc.perform(get("/profile").with(googleUser()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("관리자 승인 대기 중")));
        mockMvc.perform(get("/").with(googleUser()))
                .andExpect(content().string(containsString("baek yu kim")))
                .andExpect(content().string(not(containsString("/media/photo/students/94/"))));

        mockMvc.perform(get("/admin/profile-requests").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("김백유")))
                .andExpect(content().string(containsString("GOOGLE")))
                .andExpect(content().string(containsString("google@example.test")))
                .andExpect(content().string(containsString("https://images.example.test/google-profile.jpg")))
                .andExpect(content().string(not(containsString("google-profile-flow"))));

        mockMvc.perform(post("/admin/profile-requests/{userId}/approve", account.getId())
                        .param("reviewedStudentId", alumnus.getId().toString())
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertThat(userRepository.findById(account.getId()).orElseThrow().getProfileApprovalStatus())
                .isEqualTo(ProfileApprovalStatus.APPROVED);
        mockMvc.perform(get("/profile").with(googleUser()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("승인된 앨범 프로필")));
        mockMvc.perform(get("/").with(googleUser()))
                .andExpect(content().string(containsString("김백유")))
                .andExpect(content().string(containsString("/media/photo/students/94/" + alumnus.getId())));
    }

    @Test
    void 일반_사용자는_관리자_승인_페이지에_접근할_수_없다() throws Exception {
        mockMvc.perform(get("/admin/profile-requests").with(googleUser()))
                .andExpect(status().isForbidden());
    }

    @Test
    void 관리자_승인_화면에_세_Provider와_선택정보_누락을_안전하게_표시한다() throws Exception {
        account.requestStudent(alumnus);
        userRepository.saveAndFlush(account);

        User kakao = User.createOAuthUser(
                OAuthProvider.KAKAO, "secret-kakao-id", null, "카카오 사용자", null);
        kakao.requestStudent(alumnus);
        userRepository.saveAndFlush(kakao);

        User naver = User.createOAuthUser(
                OAuthProvider.NAVER, "secret-naver-id", "naver@example.test", "네이버 사용자",
                "https://images.example.test/naver-profile.jpg");
        naver.requestStudent(alumnus);
        userRepository.saveAndFlush(naver);

        mockMvc.perform(get("/admin/profile-requests").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("GOOGLE")))
                .andExpect(content().string(containsString("KAKAO")))
                .andExpect(content().string(containsString("NAVER")))
                .andExpect(content().string(containsString("카카오 사용자")))
                .andExpect(content().string(containsString("네이버 사용자")))
                .andExpect(content().string(containsString("제공되지 않음")))
                .andExpect(content().string(not(containsString("secret-kakao-id"))))
                .andExpect(content().string(not(containsString("secret-naver-id"))));
    }

    @Test
    void 같은_반_동명이인_사진이_모두_후보로_보인다() throws Exception {
        Student sameName = new Student();
        sameName.setClassroom(alumnus.getClassroom());
        sameName.setName("김백유");
        sameName.setPersonalPhoto("photos/students/another.jpg");
        studentRepository.saveAndFlush(sameName);

        mockMvc.perform(get("/profile").param("classNum", "94").param("name", "김백유")
                        .with(googleUser()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("candidates", hasSize(2)));
    }

    @Test
    void 초대_권한이_없는_반의_학생_사진은_프로필_찾기에서_보이지_않는다() throws Exception {
        Classroom otherClassroom = new Classroom();
        otherClassroom.setClassNum(95);
        otherClassroom.setHomeroomTeacher("다른 반 교사");
        otherClassroom = classroomRepository.save(otherClassroom);
        Student otherStudent = new Student();
        otherStudent.setClassroom(otherClassroom);
        otherStudent.setName("김백유");
        otherStudent.setPersonalPhoto("photos/students/other.jpg");
        studentRepository.save(otherStudent);

        mockMvc.perform(get("/profile").param("classNum", "95").param("name", "김백유")
                        .with(googleUser()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("초대 코드를 먼저 등록해야 사진을 찾을 수 있습니다.")))
                .andExpect(content().string(not(containsString("other.jpg"))));
    }

    @Test
    void 관리자_반려_후에는_다시_신청할_수_있다() throws Exception {
        account.requestStudent(alumnus);
        userRepository.saveAndFlush(account);

        mockMvc.perform(post("/admin/profile-requests/{userId}/reject", account.getId())
                        .param("reviewedStudentId", alumnus.getId().toString())
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection());

        User rejected = userRepository.findById(account.getId()).orElseThrow();
        assertThat(rejected.getProfileApprovalStatus()).isEqualTo(ProfileApprovalStatus.REJECTED);
        assertThat(rejected.getSelectedStudent()).isNull();

        mockMvc.perform(post("/profile/student")
                        .param("studentId", alumnus.getId().toString())
                        .param("classNum", "94")
                        .param("name", "김백유")
                        .with(googleUser()).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(userRepository.findById(account.getId()).orElseThrow().getProfileApprovalStatus())
                .isEqualTo(ProfileApprovalStatus.PENDING);
    }

    @Test
    void 일반_사용자는_신청을_직접_승인할_수_없다() throws Exception {
        account.requestStudent(alumnus);
        userRepository.saveAndFlush(account);

        mockMvc.perform(post("/admin/profile-requests/{userId}/approve", account.getId())
                        .param("reviewedStudentId", alumnus.getId().toString())
                        .with(googleUser()).with(csrf()))
                .andExpect(status().isForbidden());
        assertThat(userRepository.findById(account.getId()).orElseThrow().getProfileApprovalStatus())
                .isEqualTo(ProfileApprovalStatus.PENDING);
    }

    @Test
    void 이미_승인된_학생_사진을_다른_계정에_중복_승인하지_않는다() throws Exception {
        account.requestStudent(alumnus);
        account.approveStudent();
        userRepository.saveAndFlush(account);

        User second = User.createOAuthUser(OAuthProvider.GOOGLE,
                "another-google-user", "another@example.test", "another", null);
        second.requestStudent(alumnus);
        second = userRepository.saveAndFlush(second);

        mockMvc.perform(post("/admin/profile-requests/{userId}/approve", second.getId())
                        .param("reviewedStudentId", alumnus.getId().toString())
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(userRepository.findById(second.getId()).orElseThrow().getProfileApprovalStatus())
                .isEqualTo(ProfileApprovalStatus.PENDING);
    }

    @Test
    void 관리자가_확인한_사진과_현재_신청한_사진이_달라지면_승인하지_않는다() throws Exception {
        Student another = new Student();
        another.setClassroom(alumnus.getClassroom());
        another.setName("김백유");
        another = studentRepository.saveAndFlush(another);
        account.requestStudent(another);
        userRepository.saveAndFlush(account);

        mockMvc.perform(post("/admin/profile-requests/{userId}/approve", account.getId())
                        .param("reviewedStudentId", alumnus.getId().toString())
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertThat(userRepository.findById(account.getId()).orElseThrow().getProfileApprovalStatus())
                .isEqualTo(ProfileApprovalStatus.PENDING);
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor googleUser() {
        return oauth2Login().authorities(new SimpleGrantedAuthority("ROLE_USER")).attributes(attributes -> {
            attributes.put("sub", "google-profile-flow");
            attributes.put("name", "baek yu kim");
            attributes.put("email", "google@example.test");
        });
    }
}
