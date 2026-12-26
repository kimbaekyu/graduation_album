package com.elementaryschool.graduation_album.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(name = "album_access", uniqueConstraints = {
        @UniqueConstraint(name = "uk_album_access_user_classroom", columnNames = {"user_id", "classroom_id"})
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AlbumAccess {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "classroom_id", nullable = false)
    private Classroom classroom;

    private LocalDateTime grantedAt;

    private AlbumAccess(User user, Classroom classroom) {
        this.user = Objects.requireNonNull(user, "user must not be null");
        this.classroom = Objects.requireNonNull(classroom, "classroom must not be null");
        this.grantedAt = LocalDateTime.now();
    }

    public static AlbumAccess grant(User user, Classroom classroom) {
        return new AlbumAccess(user, classroom);
    }
}
