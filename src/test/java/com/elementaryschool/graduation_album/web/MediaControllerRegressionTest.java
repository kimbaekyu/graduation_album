package com.elementaryschool.graduation_album.web;

import com.elementaryschool.graduation_album.domain.AlbumAccess;
import com.elementaryschool.graduation_album.domain.Classroom;
import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.Student;
import com.elementaryschool.graduation_album.domain.Teacher;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.repository.AlbumAccessRepository;
import com.elementaryschool.graduation_album.repository.ClassroomRepository;
import com.elementaryschool.graduation_album.repository.StudentRepository;
import com.elementaryschool.graduation_album.repository.TeacherRepository;
import com.elementaryschool.graduation_album.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MediaControllerRegressionTest {

    private static final Path MEDIA_ROOT = Path.of("build", "media-regression-test").toAbsolutePath();
    private static final byte[] JPEG = "fake-jpeg-content".getBytes(java.nio.charset.StandardCharsets.UTF_8);
    private static final byte[] VIDEO = "fake-mp4-content".getBytes(java.nio.charset.StandardCharsets.UTF_8);

    @DynamicPropertySource
    static void mediaProperties(DynamicPropertyRegistry registry) {
        registry.add("app.media.base-path", () -> MEDIA_ROOT.toString());
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private AlbumAccessRepository albumAccessRepository;

    private Classroom classroom;
    private Student student;
    private Teacher teacher;
    private User oauthUser;

    @BeforeEach
    void setUp() throws Exception {
        write("photos/classroom.jpg", JPEG);
        write("photos/student.jpg", JPEG);
        write("photos/hand-letter.jpg", JPEG);
        write("photos/teacher.jpg", JPEG);
        write("videos/teacher.mp4", VIDEO);
        write("videos/students.mp4", VIDEO);

        classroom = new Classroom();
        classroom.setClassNum(81);
        classroom.setHomeroomTeacher("미디어 테스트 교사");
        classroom.setClassGroupPhoto("photos/classroom.jpg");
        classroom.setClassVideoLetter("videos/teacher.mp4");
        classroom.setStudentVideoLetter("videos/students.mp4");
        classroom = classroomRepository.save(classroom);

        student = new Student();
        student.setClassroom(classroom);
        student.setName("미디어 학생");
        student.setPersonalPhoto("photos/student.jpg");
        student.setHandLetterPhoto("photos/hand-letter.jpg");
        student = studentRepository.save(student);

        teacher = new Teacher();
        teacher.setClassroom(classroom);
        teacher.setName("미디어 교사");
        teacher.setTeacherPhoto("photos/teacher.jpg");
        teacher = teacherRepository.save(teacher);

        oauthUser = userRepository.save(User.createOAuthUser(
                OAuthProvider.GOOGLE, "media-user", "media@example.test", "미디어 사용자", null));
    }

    @AfterEach
    void tearDown() throws Exception {
        albumAccessRepository.deleteAll();
        teacherRepository.deleteAll();
        studentRepository.deleteAll();
        userRepository.deleteAll();
        classroomRepository.deleteAll();
        Files.deleteIfExists(MEDIA_ROOT.getParent().resolve("outside-media-regression.jpg"));
    }

    @Test
    void ADMIN은_모든_사진과_영상을_정확한_타입과_내용으로_받는다() throws Exception {
        assertMedia("/media/photo/teachers/" + teacher.getId(), "image/jpeg", JPEG);
        assertMedia("/media/photo/students/81/" + student.getId(), "image/jpeg", JPEG);
        assertMedia("/media/photo/students/hand-letter/81/" + student.getId(), "image/jpeg", JPEG);
        assertMedia("/media/photo/classrooms/81", "image/jpeg", JPEG);
        assertMedia("/media/video/teachers/81", "video/mp4", VIDEO);
        assertMedia("/media/video/students/81", "video/mp4", VIDEO);
    }

    @Test
    void 초대권한이_없는_USER는_미디어를_볼_수_없고_권한을_받으면_볼_수_있다() throws Exception {
        mockMvc.perform(get("/media/photo/students/81/" + student.getId()).with(oauthUser()))
                .andExpect(status().isForbidden());

        albumAccessRepository.save(AlbumAccess.grant(oauthUser, classroom));

        mockMvc.perform(get("/media/photo/students/81/" + student.getId()).with(oauthUser()))
                .andExpect(status().isOk())
                .andExpect(content().bytes(JPEG));
    }

    @Test
    void URL의_반과_학생의_실제_반이_다르면_404를_반환한다() throws Exception {
        mockMvc.perform(get("/media/photo/students/82/" + student.getId())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/media/photo/students/hand-letter/82/" + student.getId())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void 파일이_없거나_미디어_루트_밖의_경로면_404를_반환한다() throws Exception {
        classroom.setClassGroupPhoto("photos/missing.jpg");
        classroomRepository.save(classroom);
        mockMvc.perform(get("/media/photo/classrooms/81").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());

        Path outside = MEDIA_ROOT.getParent().resolve("outside-media-regression.jpg");
        Files.createDirectories(outside.getParent());
        Files.write(outside, JPEG);
        student.setPersonalPhoto("../outside-media-regression.jpg");
        studentRepository.save(student);

        mockMvc.perform(get("/media/photo/students/81/" + student.getId())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    private void assertMedia(String url, String contentType, byte[] expected) throws Exception {
        mockMvc.perform(get(url).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(contentType))
                .andExpect(content().bytes(expected))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-cache")));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor oauthUser() {
        return oauth2Login().authorities(new SimpleGrantedAuthority("ROLE_USER")).attributes(attributes -> {
            attributes.put("provider", "GOOGLE");
            attributes.put("providerId", "media-user");
            attributes.put("sub", "media-user");
            attributes.put("name", "미디어 사용자");
        });
    }

    private void write(String relativePath, byte[] content) throws Exception {
        Path file = MEDIA_ROOT.resolve(relativePath);
        Files.createDirectories(file.getParent());
        Files.write(file, content);
    }
}
