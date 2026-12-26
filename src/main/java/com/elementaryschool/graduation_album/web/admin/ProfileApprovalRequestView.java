package com.elementaryschool.graduation_album.web.admin;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.Student;
import com.elementaryschool.graduation_album.domain.User;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Limits the information exposed to the administrator view. Provider IDs,
 * tokens and other authentication internals are deliberately not included.
 */
public record ProfileApprovalRequestView(
        Long userId,
        OAuthProvider provider,
        String oauthName,
        String oauthEmail,
        String oauthProfileImageUrl,
        Long studentId,
        int classNum,
        String studentName,
        String studentPhotoUrl,
        String requestedAtText
) {

    private static final DateTimeFormatter REQUEST_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static ProfileApprovalRequestView from(User user) {
        Student student = user.getSelectedStudent();
        if (student == null || student.getClassroom() == null) {
            throw new IllegalStateException("Pending profile request must have a student and classroom");
        }
        String studentPhotoUrl = student.getPersonalPhoto() == null || student.getPersonalPhoto().isBlank()
                ? null
                : "/media/photo/students/" + student.getClassroom().getClassNum() + "/" + student.getId();
        return new ProfileApprovalRequestView(
                user.getId(),
                user.getProvider(),
                user.getName(),
                user.getEmail(),
                user.getProfileImageUrl(),
                student.getId(),
                student.getClassroom().getClassNum(),
                student.getName(),
                studentPhotoUrl,
                formatRequestedAt(user.getProfileRequestedAt())
        );
    }

    private static String formatRequestedAt(LocalDateTime requestedAt) {
        return requestedAt == null ? null : requestedAt.format(REQUEST_TIME_FORMAT);
    }
}
