package com.elementaryschool.graduation_album.security;

import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.security.oauth.OAuth2UserIdentity;
import com.elementaryschool.graduation_album.service.InvitationService;
import com.elementaryschool.graduation_album.service.UserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class AlbumAccessGuard {

    private final InvitationService invitationService;
    private final UserService userService;

    public AlbumAccessGuard(InvitationService invitationService, UserService userService) {
        this.invitationService = invitationService;
        this.userService = userService;
    }

    public void requireClassroomAccess(Authentication authentication, int classNum) {
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()))) {
            return;
        }
        if (!(authentication instanceof OAuth2AuthenticationToken oauthAuthentication)) {
            throw new AccessDeniedException("OAuth login is required");
        }
        OAuth2UserIdentity identity = OAuth2UserIdentity.from(oauthAuthentication);
        User user = userService.findOAuthUser(identity.provider(), identity.providerId())
                .orElseThrow(() -> new AccessDeniedException("OAuth user was not found"));
        if (!invitationService.hasAccess(user, classNum)) {
            throw new AccessDeniedException("Invitation access is required for this classroom");
        }
    }
}
