package com.elementaryschool.graduation_album.web;

import com.elementaryschool.graduation_album.domain.Classroom;
import com.elementaryschool.graduation_album.domain.Student;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.repository.ClassroomRepository;
import com.elementaryschool.graduation_album.repository.StudentRepository;
import com.elementaryschool.graduation_album.security.oauth.OAuth2UserIdentity;
import com.elementaryschool.graduation_album.service.UserService;
import com.elementaryschool.graduation_album.service.InvitationService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.List;

@Controller
public class ProfileController {

    private final ClassroomRepository classroomRepository;
    private final StudentRepository studentRepository;
    private final UserService userService;
    private final InvitationService invitationService;

    public ProfileController(ClassroomRepository classroomRepository,
                             StudentRepository studentRepository,
                             UserService userService,
                             InvitationService invitationService) {
        this.classroomRepository = classroomRepository;
        this.studentRepository = studentRepository;
        this.userService = userService;
        this.invitationService = invitationService;
    }

    @GetMapping("/profile")
    public String profile(@RequestParam(required = false) Integer classNum,
                          @RequestParam(required = false) String name,
                          Authentication authentication,
                          Model model) {
        User user = currentUser(authentication);
        model.addAttribute("classrooms", classroomRepository.findAll().stream()
                .sorted(Comparator.comparingInt(Classroom::getClassNum))
                .toList());
        model.addAttribute("selectedClassNum", classNum);
        model.addAttribute("searchName", name == null ? "" : name.trim());
        model.addAttribute("googleName", user.getName());
        model.addAttribute("linkedStudent", user.getProfileApprovalStatus() == null
                ? null : user.getSelectedStudent());
        model.addAttribute("profileStatus", user.getProfileApprovalStatus());

        boolean hasClassAccess = classNum != null && invitationService.hasAccess(user, classNum);
        model.addAttribute("hasSelectedClassAccess", hasClassAccess);
        List<Student> candidates = !hasClassAccess || name == null || name.isBlank()
                ? List.of() : classroomRepository.findByClassNum(classNum)
                .map(studentRepository::findAllByClassroomOrderByNameAsc)
                .orElse(List.of());

        String requestedName = name == null ? "" : name.trim();
        candidates = candidates.stream()
                .filter(student -> requestedName.equals(student.getName()))
                .toList();
        model.addAttribute("candidates", candidates);
        return "profile";
    }

    @PostMapping("/profile/student")
    public String selectStudent(@RequestParam Long studentId,
                                @RequestParam Integer classNum,
                                @RequestParam String name,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        User user = currentUser(authentication);
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student was not found"));

        if (name == null || !student.getName().equals(name.trim())
                || student.getClassroom().getClassNum() != classNum) {
            throw new IllegalArgumentException("The selected student does not match the requested name and class");
        }
        if (!invitationService.hasAccess(user, classNum)) {
            throw new AccessDeniedException("Invitation access is required before selecting an album profile");
        }

        userService.requestStudent(user.getProvider(), user.getProviderId(), student);
        redirectAttributes.addFlashAttribute("message", "신청이 접수되었습니다. 관리자 승인 후 사진이 표시됩니다.");
        return "redirect:/profile";
    }

    private User currentUser(Authentication authentication) {
        if (!(authentication instanceof OAuth2AuthenticationToken oauthAuthentication)) {
            throw new IllegalStateException("OAuth login is required");
        }
        OAuth2UserIdentity identity = OAuth2UserIdentity.from(oauthAuthentication);
        return userService.findOAuthUser(identity.provider(), identity.providerId())
                .orElseThrow(() -> new IllegalStateException("OAuth user was not found"));
    }
}
