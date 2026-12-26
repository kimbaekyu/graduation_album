package com.elementaryschool.graduation_album.web;

import com.elementaryschool.graduation_album.domain.ProfileApprovalStatus;
import com.elementaryschool.graduation_album.domain.Student;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.security.oauth.OAuth2UserIdentity;
import com.elementaryschool.graduation_album.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Makes the signed-in OAuth user's display information available to all
 * Thymeleaf pages without duplicating authentication logic in every controller.
 */
@ControllerAdvice
public class CurrentUserViewAdvice {

    private final UserService userService;

    public CurrentUserViewAdvice(UserService userService) {
        this.userService = userService;
    }

    @ModelAttribute("currentOAuthUser")
    public CurrentOAuthUser currentOAuthUser(Authentication authentication) {
        if (!(authentication instanceof OAuth2AuthenticationToken oauthAuthentication)) {
            return null;
        }

        OAuth2User user = oauthAuthentication.getPrincipal();
        OAuth2UserIdentity identity = OAuth2UserIdentity.from(oauthAuthentication);
        String name = text(user.getAttribute("name"));
        String email = text(user.getAttribute("email"));
        User storedUser = userService.findOAuthUser(identity.provider(), identity.providerId()).orElse(null);
        Student selectedStudent = storedUser == null ? null : storedUser.getSelectedStudent();

        if (selectedStudent != null && storedUser.getProfileApprovalStatus() == ProfileApprovalStatus.APPROVED) {
            String photoUrl = selectedStudent.getPersonalPhoto() == null || selectedStudent.getPersonalPhoto().isBlank()
                    ? null
                    : "/media/photo/students/" + selectedStudent.getClassroom().getClassNum() + "/" + selectedStudent.getId();
            return new CurrentOAuthUser(selectedStudent.getName(), photoUrl, true);
        }

        return new CurrentOAuthUser(
                name != null ? name : (email != null ? email : "졸업앨범 친구"),
                null,
                false
        );
    }

    private String text(Object value) {
        if (!(value instanceof String text)) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public record CurrentOAuthUser(String displayName, String profileImageUrl, boolean profileComplete) {
    }
}
