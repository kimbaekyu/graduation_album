package com.elementaryschool.graduation_album.web;

import com.elementaryschool.graduation_album.repository.StudentRepository;
import com.elementaryschool.graduation_album.security.AlbumAccessGuard;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;

@Controller
public class StudentController {

    private final StudentRepository studentRepository;
    private final AlbumAccessGuard albumAccessGuard;

    public StudentController(StudentRepository studentRepository, AlbumAccessGuard albumAccessGuard) {
        this.studentRepository = studentRepository;
        this.albumAccessGuard = albumAccessGuard;
    }

    @GetMapping("/students/{id}")
    public String studentDetail(@PathVariable Long id, Model model, Authentication authentication) {
        var student = studentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        albumAccessGuard.requireClassroomAccess(authentication, student.getClassroom().getClassNum());
        model.addAttribute("student", student);
        return "student";
    }
}


