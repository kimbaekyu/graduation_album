package com.elementaryschool.graduation_album.web;


import com.elementaryschool.graduation_album.domain.Classroom;
import com.elementaryschool.graduation_album.domain.Student;
import com.elementaryschool.graduation_album.domain.Teacher;
import com.elementaryschool.graduation_album.repository.ClassroomRepository;
import com.elementaryschool.graduation_album.repository.StudentRepository;
import com.elementaryschool.graduation_album.repository.TeacherRepository;
import com.elementaryschool.graduation_album.security.AlbumAccessGuard;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;


import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

@Controller
@RequestMapping("/media")
public class MediaController {

    @Value("${app.media.base-path}")
    private String basePath;

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final ClassroomRepository classroomRepository;
    private final AlbumAccessGuard albumAccessGuard;

    // ✅ 생성자 주입
    public MediaController(StudentRepository studentRepository,
                           TeacherRepository teacherRepository,
                           ClassroomRepository classroomRepository,
                           AlbumAccessGuard albumAccessGuard) {
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.classroomRepository = classroomRepository;
        this.albumAccessGuard = albumAccessGuard;
    }

    /* ================= 공통 ================= */
    private ResponseEntity<Resource> serve(String storedPath, MediaType mediaType) {
        Path mediaRoot = Path.of(basePath).toAbsolutePath().normalize();
        Path candidate = mediaRoot.resolve(storedPath).normalize();
        if (!candidate.startsWith(mediaRoot) || !Files.isRegularFile(candidate) || !Files.isReadable(candidate)) {
            return ResponseEntity.notFound().build();
        }

        try {
            Path realRoot = mediaRoot.toRealPath();
            Path realFile = candidate.toRealPath();
            if (!realFile.startsWith(realRoot)) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .contentLength(Files.size(realFile))
                    .cacheControl(CacheControl.noCache())
                    .body(new FileSystemResource(realFile));
        } catch (IOException exception) {
            return ResponseEntity.notFound().build();
        }
    }

    /* ================= 사진 ================= */

    // 1️⃣ 선생님 개인 사진
    @GetMapping("/photo/teachers/{teacherId}")
    public ResponseEntity<Resource> teacherPhoto(@PathVariable Long teacherId, Authentication authentication) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        albumAccessGuard.requireClassroomAccess(authentication, teacher.getClassroom().getClassNum());

        if (teacher.getTeacherPhoto() == null || teacher.getTeacherPhoto().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return serve(teacher.getTeacherPhoto(), MediaType.IMAGE_JPEG);
    }

    //학생 개인 사진
    @GetMapping("/photo/students/{classNum}/{studentId}")
    public ResponseEntity<Resource> studentPhoto(
            @PathVariable Integer classNum,
            @PathVariable Long studentId,
            Authentication authentication) {

            // DB에서 학생 정보 조회
            Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            if (student.getClassroom().getClassNum() != classNum) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            albumAccessGuard.requireClassroomAccess(authentication, student.getClassroom().getClassNum());

            // 사진 경로가 없으면 404
            if (student.getPersonalPhoto() == null || student.getPersonalPhoto().isBlank()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }

            // DB에 저장된 경로를 그대로 사용
            return serve(student.getPersonalPhoto(), MediaType.IMAGE_JPEG);
    }

    //학생 개인 손글씨 사진
    @GetMapping("/photo/students/hand-letter/{classNum}/{studentId}")
    public ResponseEntity<Resource> studentHandLetter(
            @PathVariable Integer classNum,
            @PathVariable Long studentId,
            Authentication authentication) {

            // DB에서 학생 정보 조회
            Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            if (student.getClassroom().getClassNum() != classNum) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            albumAccessGuard.requireClassroomAccess(authentication, student.getClassroom().getClassNum());

            // 사진 경로가 없으면 404
            if (student.getHandLetterPhoto() == null || student.getHandLetterPhoto().isBlank()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }

            return serve(student.getHandLetterPhoto(), MediaType.IMAGE_JPEG);
    }

    //반 별 학생 단체 사진
    @GetMapping("/photo/classrooms/{classNum}")
    public ResponseEntity<Resource> classroomPhoto(@PathVariable Integer classNum, Authentication authentication) {
        albumAccessGuard.requireClassroomAccess(authentication, classNum);
        Classroom classroom = classroomRepository.findByClassNum(classNum)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (classroom.getClassGroupPhoto() == null || classroom.getClassGroupPhoto().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return serve(classroom.getClassGroupPhoto(), MediaType.IMAGE_JPEG);
    }

    /* ================= 영상 ================= */

    // 선생님 편지 영상
    @GetMapping("/video/teachers/{classNum}")
    public ResponseEntity<Resource> teacherVideo(@PathVariable Integer classNum, Authentication authentication) {
        albumAccessGuard.requireClassroomAccess(authentication, classNum);
        Classroom classroom = classroomRepository.findByClassNum(classNum)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (classroom.getClassVideoLetter() == null || classroom.getClassVideoLetter().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return serve(classroom.getClassVideoLetter(), MediaType.valueOf("video/mp4"));
    }

    // 6️⃣ 학생 단체 편지 영상
    @GetMapping("/video/students/{classNum}")
    public ResponseEntity<Resource> classroomVideo(@PathVariable Integer classNum, Authentication authentication) {
        albumAccessGuard.requireClassroomAccess(authentication, classNum);
        Classroom classroom = classroomRepository.findByClassNum(classNum)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (classroom.getStudentVideoLetter() == null || classroom.getStudentVideoLetter().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return serve(classroom.getStudentVideoLetter(), MediaType.valueOf("video/mp4"));
    }
}
