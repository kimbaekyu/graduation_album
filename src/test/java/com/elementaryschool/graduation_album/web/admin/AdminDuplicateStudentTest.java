package com.elementaryschool.graduation_album.web.admin;

import com.elementaryschool.graduation_album.domain.Classroom;
import com.elementaryschool.graduation_album.domain.Student;
import com.elementaryschool.graduation_album.repository.ClassroomRepository;
import com.elementaryschool.graduation_album.repository.StudentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminDuplicateStudentTest {

    @Autowired MockMvc mockMvc;
    @Autowired StudentRepository studentRepository;
    @Autowired ClassroomRepository classroomRepository;

    private Classroom classroom;

    @BeforeEach
    void setUp() {
        classroom = new Classroom();
        classroom.setClassNum(93);
        classroom.setHomeroomTeacher("테스트 교사");
        classroom = classroomRepository.saveAndFlush(classroom);
        Student first = new Student();
        first.setClassroom(classroom);
        first.setName("김백유");
        studentRepository.saveAndFlush(first);
    }

    @AfterEach
    void tearDown() {
        studentRepository.deleteAll();
        classroomRepository.deleteAll();
    }

    @Test
    void 같은_반_같은_이름은_명시적인_동명이인_버튼을_눌러야_저장된다() throws Exception {
        mockMvc.perform(post("/admin/students/new")
                        .param("classroomId", classroom.getId().toString())
                        .param("name", "김백유")
                        .param("gender", "M")
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("동명이인으로 추가")));
        assertThat(studentRepository.findAllByClassroomOrderByNameAsc(classroom)).hasSize(1);

        mockMvc.perform(post("/admin/students/new")
                        .param("classroomId", classroom.getId().toString())
                        .param("name", "김백유")
                        .param("gender", "M")
                        .param("allowSameName", "true")
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(studentRepository.findAllByClassroomOrderByNameAsc(classroom)).hasSize(2);
    }
}
