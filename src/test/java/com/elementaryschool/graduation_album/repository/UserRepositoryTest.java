package com.elementaryschool.graduation_album.repository;

import com.elementaryschool.graduation_album.domain.OAuthProvider;
import com.elementaryschool.graduation_album.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void provider와_providerId로_사용자를_조회한다() {
        User saved = userRepository.saveAndFlush(User.createOAuthUser(
                OAuthProvider.GOOGLE,
                "google-123",
                "user@example.com",
                "홍길동",
                null
        ));

        Optional<User> found = userRepository.findByProviderAndProviderId(
                OAuthProvider.GOOGLE, "google-123");

        assertThat(found).contains(saved);
    }

    @Test
    void 같은_provider와_providerId는_중복_저장할_수_없다() {
        userRepository.saveAndFlush(User.createOAuthUser(
                OAuthProvider.KAKAO, "duplicate-id", null, "사용자 1", null));

        User duplicate = User.createOAuthUser(
                OAuthProvider.KAKAO, "duplicate-id", null, "사용자 2", null);

        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void provider가_다르면_providerId가_같아도_저장할_수_있다() {
        userRepository.saveAndFlush(User.createOAuthUser(
                OAuthProvider.GOOGLE, "same-id", null, "Google 사용자", null));
        userRepository.saveAndFlush(User.createOAuthUser(
                OAuthProvider.NAVER, "same-id", null, "Naver 사용자", null));

        assertThat(userRepository.findByProviderAndProviderId(OAuthProvider.GOOGLE, "same-id"))
                .isPresent();
        assertThat(userRepository.findByProviderAndProviderId(OAuthProvider.NAVER, "same-id"))
                .isPresent();
    }
}
