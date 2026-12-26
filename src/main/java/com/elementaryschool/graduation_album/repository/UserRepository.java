package com.elementaryschool.graduation_album.repository;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.ProfileApprovalStatus;
import com.elementaryschool.graduation_album.domain.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = {"selectedStudent", "selectedStudent.classroom"})
    Optional<User> findByProviderAndProviderId(OAuthProvider provider, String providerId);

    @EntityGraph(attributePaths = {"selectedStudent", "selectedStudent.classroom"})
    List<User> findAllByProfileApprovalStatusOrderByIdAsc(ProfileApprovalStatus status);

    boolean existsBySelectedStudent_IdAndProfileApprovalStatusAndIdNot(
            Long studentId, ProfileApprovalStatus status, Long userId);
}
