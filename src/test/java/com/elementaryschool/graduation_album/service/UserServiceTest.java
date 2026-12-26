package com.elementaryschool.graduation_album.service;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.Role;
import com.elementaryschool.graduation_album.domain.Student;
import com.elementaryschool.graduation_album.domain.ProfileApprovalStatus;
import com.elementaryschool.graduation_album.domain.User;
import com.elementaryschool.graduation_album.repository.UserRepository;
import com.elementaryschool.graduation_album.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void 신규_OAuth_사용자는_USER_권한으로_저장된다() {
        when(userRepository.findByProviderAndProviderId(OAuthProvider.GOOGLE, "google-123"))
                .thenReturn(Optional.empty());
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User user = userService.findOrCreateOAuthUser(
                OAuthProvider.GOOGLE,
                "google-123",
                "user@example.com",
                "홍길동",
                "https://example.com/profile.jpg"
        );

        assertThat(user.getProvider()).isEqualTo(OAuthProvider.GOOGLE);
        assertThat(user.getProviderId()).isEqualTo("google-123");
        assertThat(user.getRole()).isEqualTo(Role.USER);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void 기존_OAuth_사용자는_새로_저장하지_않고_프로필을_갱신한다() {
        User existingUser = User.createOAuthUser(
                OAuthProvider.GOOGLE,
                "google-123",
                "old@example.com",
                "이전 이름",
                null
        );
        when(userRepository.findByProviderAndProviderId(OAuthProvider.GOOGLE, "google-123"))
                .thenReturn(Optional.of(existingUser));

        User result = userService.findOrCreateOAuthUser(
                OAuthProvider.GOOGLE,
                "google-123",
                "new@example.com",
                "새 이름",
                "https://example.com/new.jpg"
        );

        assertThat(result).isSameAs(existingUser);
        assertThat(result.getEmail()).isEqualTo("new@example.com");
        assertThat(result.getName()).isEqualTo("새 이름");
        assertThat(result.getProfileImageUrl()).isEqualTo("https://example.com/new.jpg");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void provider가_다르면_providerId가_같아도_다른_사용자로_생성된다() {
        when(userRepository.findByProviderAndProviderId(OAuthProvider.GOOGLE, "same-id"))
                .thenReturn(Optional.empty());
        when(userRepository.findByProviderAndProviderId(OAuthProvider.KAKAO, "same-id"))
                .thenReturn(Optional.empty());
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User googleUser = userService.findOrCreateOAuthUser(
                OAuthProvider.GOOGLE, "same-id", null, "Google 사용자", null);
        User kakaoUser = userService.findOrCreateOAuthUser(
                OAuthProvider.KAKAO, "same-id", null, "Kakao 사용자", null);

        assertThat(googleUser.getProvider()).isEqualTo(OAuthProvider.GOOGLE);
        assertThat(kakaoUser.getProvider()).isEqualTo(OAuthProvider.KAKAO);
        assertThat(googleUser).isNotSameAs(kakaoUser);
    }

    @Test
    void provider가_null이면_예외가_발생한다() {
        assertThatThrownBy(() -> userService.findOrCreateOAuthUser(
                null, "provider-id", null, null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("provider must not be null");
    }

    @Test
    void providerId가_공백이면_예외가_발생한다() {
        assertThatThrownBy(() -> userService.findOrCreateOAuthUser(
                OAuthProvider.NAVER, "  ", null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("providerId must not be blank");
    }

    @Test
    void OAuth_사용자가_학생을_선택하면_승인_대기_상태가_된다() {
        User existingUser = User.createOAuthUser(OAuthProvider.GOOGLE, "google-123", null, "사용자", null);
        Student student = new Student();
        when(userRepository.findByProviderAndProviderId(OAuthProvider.GOOGLE, "google-123"))
                .thenReturn(Optional.of(existingUser));

        userService.requestStudent(OAuthProvider.GOOGLE, "google-123", student);

        assertThat(existingUser.getSelectedStudent()).isSameAs(student);
        assertThat(existingUser.getProfileApprovalStatus()).isEqualTo(ProfileApprovalStatus.PENDING);
        assertThat(existingUser.getProfileRequestedAt()).isNotNull();
    }
}
