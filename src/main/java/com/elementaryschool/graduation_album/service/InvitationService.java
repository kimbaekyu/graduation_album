package com.elementaryschool.graduation_album.service;

import com.elementaryschool.graduation_album.domain.AlbumAccess;
import com.elementaryschool.graduation_album.domain.Classroom;
import com.elementaryschool.graduation_album.domain.Invitation;
import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.repository.AlbumAccessRepository;
import com.elementaryschool.graduation_album.repository.ClassroomRepository;
import com.elementaryschool.graduation_album.repository.InvitationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class InvitationService {

    private static final char[] CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private final SecureRandom secureRandom = new SecureRandom();

    private final InvitationRepository invitationRepository;
    private final AlbumAccessRepository albumAccessRepository;
    private final ClassroomRepository classroomRepository;
    private final UserService userService;

    public InvitationService(InvitationRepository invitationRepository,
                             AlbumAccessRepository albumAccessRepository,
                             ClassroomRepository classroomRepository,
                             UserService userService) {
        this.invitationRepository = invitationRepository;
        this.albumAccessRepository = albumAccessRepository;
        this.classroomRepository = classroomRepository;
        this.userService = userService;
    }

    @Transactional
    public Invitation createInvitation(int classNum, Integer maxUses, LocalDateTime expiresAt) {
        if (expiresAt != null && !expiresAt.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Expiration must be in the future");
        }
        Classroom classroom = classroomRepository.findByClassNum(classNum)
                .orElseThrow(() -> new IllegalArgumentException("Classroom was not found"));
        String code = uniqueCode();
        return invitationRepository.save(Invitation.create(classroom, code, maxUses, expiresAt));
    }

    @Transactional
    public AlbumAccess redeem(String rawCode, OAuthProvider provider, String providerId) {
        User user = userService.findOAuthUser(provider, providerId)
                .orElseThrow(() -> new IllegalStateException("OAuth user was not found"));
        String code = normalizeCode(rawCode);
        Invitation invitation = invitationRepository.lockByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Invitation code was not found"));

        if (albumAccessRepository.existsByUser_IdAndClassroom_Id(user.getId(), invitation.getClassroom().getId())) {
            throw new IllegalStateException("This classroom is already available to the user");
        }
        if (!invitation.isUsableAt(LocalDateTime.now())) {
            throw new IllegalStateException("Invitation code cannot be used");
        }

        AlbumAccess access = albumAccessRepository.save(AlbumAccess.grant(user, invitation.getClassroom()));
        invitation.consume();
        return access;
    }

    public boolean hasAccess(User user, int classNum) {
        return user != null && albumAccessRepository.existsByUser_IdAndClassroom_ClassNum(user.getId(), classNum);
    }

    public List<AlbumAccess> accessesFor(User user) {
        return user == null ? List.of() : albumAccessRepository.findAllByUser_IdOrderByClassroom_ClassNumAsc(user.getId());
    }

    public List<Invitation> invitations() {
        return invitationRepository.findAllByOrderByIdDesc();
    }

    public Invitation findByCode(String code) {
        return invitationRepository.findByCode(normalizeCode(code))
                .orElseThrow(() -> new IllegalArgumentException("Invitation code was not found"));
    }

    private String uniqueCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            String code = "ALBUM-" + randomPart(8);
            if (!invitationRepository.existsByCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Unable to generate a unique invitation code");
    }

    private String randomPart(int length) {
        StringBuilder value = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            value.append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)]);
        }
        return value.toString();
    }

    private String normalizeCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new IllegalArgumentException("Invitation code must not be blank");
        }
        return rawCode.trim().toUpperCase();
    }
}
