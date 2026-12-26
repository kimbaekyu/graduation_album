package com.elementaryschool.graduation_album.service;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.domain.Student;
import com.elementaryschool.graduation_album.domain.ProfileApprovalStatus;
import com.elementaryschool.graduation_album.repository.UserRepository;
import com.elementaryschool.graduation_album.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;

    public UserService(UserRepository userRepository, StudentRepository studentRepository) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional
    public User findOrCreateOAuthUser(OAuthProvider provider,
                                      String providerId,
                                      String email,
                                      String name,
                                      String profileImageUrl) {
        Objects.requireNonNull(provider, "provider must not be null");
        if (providerId == null || providerId.isBlank()) {
            throw new IllegalArgumentException("providerId must not be blank");
        }

        return userRepository.findByProviderAndProviderId(provider, providerId.trim())
                .map(existingUser -> {
                    existingUser.updateOAuthProfile(email, name, profileImageUrl);
                    return existingUser;
                })
                .orElseGet(() -> userRepository.save(
                        User.createOAuthUser(provider, providerId, email, name, profileImageUrl)
                ));
    }

    public java.util.Optional<User> findOAuthUser(OAuthProvider provider, String providerId) {
        if (provider == null || providerId == null || providerId.isBlank()) {
            return java.util.Optional.empty();
        }
        return userRepository.findByProviderAndProviderId(provider, providerId.trim());
    }

    @Transactional
    public User requestStudent(OAuthProvider provider, String providerId, Student student) {
        User user = findOAuthUser(provider, providerId)
                .orElseThrow(() -> new IllegalStateException("OAuth user was not found"));
        user.requestStudent(student);
        return user;
    }

    public List<User> pendingProfileRequests() {
        return userRepository.findAllByProfileApprovalStatusOrderByIdAsc(ProfileApprovalStatus.PENDING);
    }

    @Transactional
    public void approveProfile(Long userId, Long reviewedStudentId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User was not found"));
        verifyReviewedStudent(user, reviewedStudentId);
        // Serialize approvals for the same student before checking another account.
        studentRepository.lockById(reviewedStudentId)
                .orElseThrow(() -> new IllegalArgumentException("Student was not found"));
        if (userRepository
                .existsBySelectedStudent_IdAndProfileApprovalStatusAndIdNot(
                        reviewedStudentId, ProfileApprovalStatus.APPROVED, userId)) {
            throw new IllegalStateException("This student profile is already approved for another user");
        }
        user.approveStudent();
    }

    @Transactional
    public void rejectProfile(Long userId, Long reviewedStudentId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User was not found"));
        verifyReviewedStudent(user, reviewedStudentId);
        user.rejectStudent();
    }

    private void verifyReviewedStudent(User user, Long reviewedStudentId) {
        if (reviewedStudentId == null || user.getProfileApprovalStatus() != ProfileApprovalStatus.PENDING
                || user.getSelectedStudent() == null
                || !reviewedStudentId.equals(user.getSelectedStudent().getId())) {
            throw new IllegalStateException("The profile request has changed since it was reviewed");
        }
    }
}
