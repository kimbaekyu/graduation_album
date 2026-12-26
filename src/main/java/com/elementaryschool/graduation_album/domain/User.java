package com.elementaryschool.graduation_album.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.FetchType;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.time.LocalDateTime;

@Getter
@Entity
@Table(
        name = "users",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_user_provider_provider_id",
                        columnNames = {"provider", "provider_id"}
                )
        }
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OAuthProvider provider;

    @Column(name = "provider_id", nullable = false, length = 255)
    private String providerId;

    @Column(length = 320)
    private String email;

    @Column(length = 100)
    private String name;

    @Column(name = "profile_image_url", length = 1000)
    private String profileImageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /** 선택한 졸업앨범 학생 프로필. 첫 로그인 때는 비어 있을 수 있다. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student selectedStudent;

    @Enumerated(EnumType.STRING)
    @Column(name = "profile_approval_status", length = 20)
    private ProfileApprovalStatus profileApprovalStatus;

    @Column(name = "profile_requested_at")
    private LocalDateTime profileRequestedAt;

    private User(OAuthProvider provider,
                 String providerId,
                 String email,
                 String name,
                 String profileImageUrl,
                 Role role) {
        this.provider = Objects.requireNonNull(provider, "provider must not be null");
        this.providerId = requireProviderId(providerId);
        this.email = normalize(email);
        this.name = normalize(name);
        this.profileImageUrl = normalize(profileImageUrl);
        this.role = Objects.requireNonNull(role, "role must not be null");
    }

    public static User createOAuthUser(OAuthProvider provider,
                                       String providerId,
                                       String email,
                                       String name,
                                       String profileImageUrl) {
        return new User(provider, providerId, email, name, profileImageUrl, Role.USER);
    }

    public void updateOAuthProfile(String email, String name, String profileImageUrl) {
        this.email = normalize(email);
        this.name = normalize(name);
        this.profileImageUrl = normalize(profileImageUrl);
    }

    public void requestStudent(Student student) {
        this.selectedStudent = Objects.requireNonNull(student, "student must not be null");
        this.profileApprovalStatus = ProfileApprovalStatus.PENDING;
        this.profileRequestedAt = LocalDateTime.now();
    }

    public void approveStudent() {
        if (profileApprovalStatus != ProfileApprovalStatus.PENDING || selectedStudent == null) {
            throw new IllegalStateException("Only pending profile requests can be approved");
        }
        profileApprovalStatus = ProfileApprovalStatus.APPROVED;
    }

    public void rejectStudent() {
        if (profileApprovalStatus != ProfileApprovalStatus.PENDING) {
            throw new IllegalStateException("Only pending profile requests can be rejected");
        }
        profileApprovalStatus = ProfileApprovalStatus.REJECTED;
        selectedStudent = null;
    }

    private static String requireProviderId(String providerId) {
        String normalized = normalize(providerId);
        if (normalized == null) {
            throw new IllegalArgumentException("providerId must not be blank");
        }
        return normalized;
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
