package com.elementaryschool.graduation_album.web;

import com.elementaryschool.graduation_album.domain.Classroom;
import com.elementaryschool.graduation_album.repository.ClassroomRepository;
import com.elementaryschool.graduation_album.repository.StudentRepository;
import com.elementaryschool.graduation_album.repository.TeacherRepository;
import com.elementaryschool.graduation_album.security.AlbumAccessGuard;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;

@Controller
public class ClassroomController {

    private final ClassroomRepository classroomRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final AlbumAccessGuard albumAccessGuard;

    public ClassroomController(ClassroomRepository classroomRepository,
                              TeacherRepository teacherRepository,
                              StudentRepository studentRepository,
                              AlbumAccessGuard albumAccessGuard) {
        this.classroomRepository = classroomRepository;
        this.teacherRepository = teacherRepository;
        this.studentRepository = studentRepository;
        this.albumAccessGuard = albumAccessGuard;
    }

    @GetMapping("/classes/{classNum}")
    public String classPage(@PathVariable int classNum, Model model, Authentication authentication) {
        albumAccessGuard.requireClassroomAccess(authentication, classNum);
        Classroom classroom = classroomRepository.findByClassNum(classNum)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        model.addAttribute("classroom", classroom);
        model.addAttribute("teacher", teacherRepository.findByClassroom(classroom).orElse(null));
        model.addAttribute("students", studentRepository.findAllByClassroomOrderByNameAsc(classroom));

        return "classroom";
    }
}


