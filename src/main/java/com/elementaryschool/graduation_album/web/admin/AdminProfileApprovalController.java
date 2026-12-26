package com.elementaryschool.graduation_album.web.admin;

import com.elementaryschool.graduation_album.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/profile-requests")
public class AdminProfileApprovalController {

    private final UserService userService;

    public AdminProfileApprovalController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String requests(Model model) {
        model.addAttribute("requests", userService.pendingProfileRequests().stream()
                .map(ProfileApprovalRequestView::from)
                .toList());
        return "admin/profile-requests";
    }

    @PostMapping("/{userId}/approve")
    public String approve(@PathVariable Long userId,
                          @RequestParam Long reviewedStudentId,
                          RedirectAttributes redirectAttributes) {
        try {
            userService.approveProfile(userId, reviewedStudentId);
            redirectAttributes.addFlashAttribute("message", "프로필 신청을 승인했습니다.");
        } catch (IllegalStateException | IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", "승인할 수 없습니다. 신청이 변경되었거나 다른 계정에 연결된 사진입니다.");
        }
        return "redirect:/admin/profile-requests";
    }

    @PostMapping("/{userId}/reject")
    public String reject(@PathVariable Long userId,
                         @RequestParam Long reviewedStudentId,
                         RedirectAttributes redirectAttributes) {
        try {
            userService.rejectProfile(userId, reviewedStudentId);
            redirectAttributes.addFlashAttribute("message", "프로필 신청을 반려했습니다.");
        } catch (IllegalStateException | IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", "신청이 변경되었거나 이미 처리되었습니다. 목록을 새로고침해 주세요.");
        }
        return "redirect:/admin/profile-requests";
    }
}
