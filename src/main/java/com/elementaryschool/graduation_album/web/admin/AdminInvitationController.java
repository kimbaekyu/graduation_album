package com.elementaryschool.graduation_album.web.admin;

import com.elementaryschool.graduation_album.domain.Classroom;
import com.elementaryschool.graduation_album.service.InvitationService;
import com.elementaryschool.graduation_album.service.QrCodeService;
import com.elementaryschool.graduation_album.repository.ClassroomRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.Comparator;

@Controller
@RequestMapping("/admin/invitations")
public class AdminInvitationController {

    private final InvitationService invitationService;
    private final ClassroomRepository classroomRepository;
    private final QrCodeService qrCodeService;

    public AdminInvitationController(InvitationService invitationService, ClassroomRepository classroomRepository,
                                     QrCodeService qrCodeService) {
        this.invitationService = invitationService;
        this.classroomRepository = classroomRepository;
        this.qrCodeService = qrCodeService;
    }

    @GetMapping("/{code}/qr")
    @ResponseBody
    public ResponseEntity<byte[]> qr(@PathVariable String code) {
        String normalizedCode = code.trim().toUpperCase();
        invitationService.findByCode(normalizedCode);
        String inviteUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/invite")
                .queryParam("code", normalizedCode)
                .toUriString();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_PNG)
                .body(qrCodeService.png(inviteUrl, 360));
    }

    @GetMapping
    public String invitations(Model model) {
        model.addAttribute("classrooms", classroomRepository.findAll().stream()
                .sorted(Comparator.comparingInt(Classroom::getClassNum))
                .toList());
        model.addAttribute("invitations", invitationService.invitations());
        return "admin/invitations";
    }

    @PostMapping
    public String create(@RequestParam int classNum,
                         @RequestParam(required = false) Integer maxUses,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime expiresAt,
                         RedirectAttributes redirectAttributes) {
        try {
            var invitation = invitationService.createInvitation(classNum, maxUses, expiresAt);
            redirectAttributes.addFlashAttribute("message", "새 초대 코드: " + invitation.getCode());
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", "반, 사용 횟수, 만료 시각을 다시 확인해주세요.");
        }
        return "redirect:/admin/invitations";
    }
}
