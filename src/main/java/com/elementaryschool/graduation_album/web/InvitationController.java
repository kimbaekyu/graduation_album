package com.elementaryschool.graduation_album.web;

import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.security.oauth.OAuth2UserIdentity;
import com.elementaryschool.graduation_album.service.InvitationService;
import com.elementaryschool.graduation_album.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class InvitationController {

    private final InvitationService invitationService;
    private final UserService userService;

    public InvitationController(InvitationService invitationService, UserService userService) {
        this.invitationService = invitationService;
        this.userService = userService;
    }

    @GetMapping("/invite")
    public String invitationPage(@RequestParam(required = false) String code,
                                 Authentication authentication, Model model) {
        User user = currentUser(authentication);
        model.addAttribute("accesses", invitationService.accessesFor(user));
        model.addAttribute("inviteCode", code == null ? "" : code.trim().toUpperCase());
        return "invite";
    }

    @PostMapping("/invite")
    public String redeem(@RequestParam String code,
                         Authentication authentication,
                         RedirectAttributes redirectAttributes) {
        try {
            OAuth2UserIdentity identity = identity(authentication);
            invitationService.redeem(code, identity.provider(), identity.providerId());
            redirectAttributes.addFlashAttribute("message", "초대 코드가 등록되었습니다. 해당 반 앨범을 볼 수 있습니다.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("error", "사용할 수 없는 초대 코드입니다. 코드와 만료 여부를 확인해주세요.");
        }
        return "redirect:/invite";
    }

    private User currentUser(Authentication authentication) {
        OAuth2UserIdentity identity = identity(authentication);
        return userService.findOAuthUser(identity.provider(), identity.providerId())
                .orElseThrow(() -> new IllegalStateException("OAuth user was not found"));
    }

    private OAuth2UserIdentity identity(Authentication authentication) {
        if (!(authentication instanceof OAuth2AuthenticationToken oauthAuthentication)) {
            throw new IllegalStateException("OAuth login is required");
        }
        return OAuth2UserIdentity.from(oauthAuthentication);
    }
}
