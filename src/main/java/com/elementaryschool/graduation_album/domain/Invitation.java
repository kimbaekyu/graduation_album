package com.elementaryschool.graduation_album.domain;

import jakarta.persistence.Column;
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
@Table(name = "invitation", uniqueConstraints = {
        @UniqueConstraint(name = "uk_invitation_code", columnNames = "code")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Invitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "classroom_id", nullable = false)
    private Classroom classroom;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "max_uses")
    private Integer maxUses;

    @Column(name = "used_count", nullable = false)
    private int usedCount;

    private Invitation(Classroom classroom, String code, Integer maxUses, LocalDateTime expiresAt) {
        this.classroom = Objects.requireNonNull(classroom, "classroom must not be null");
        this.code = normalizeCode(code);
        this.maxUses = maxUses;
        this.expiresAt = expiresAt;
    }

    public static Invitation create(Classroom classroom, String code, Integer maxUses, LocalDateTime expiresAt) {
        if (maxUses != null && maxUses < 1) {
            throw new IllegalArgumentException("maxUses must be positive when specified");
        }
        return new Invitation(classroom, code, maxUses, expiresAt);
    }

    public boolean isUsableAt(LocalDateTime now) {
        return active
                && (expiresAt == null || expiresAt.isAfter(now))
                && (maxUses == null || usedCount < maxUses);
    }

    public void consume() {
        if (!isUsableAt(LocalDateTime.now())) {
            throw new IllegalStateException("Invitation is not usable");
        }
        usedCount++;
    }

    public void deactivate() {
        active = false;
    }

    private static String normalizeCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code must not be blank");
        }
        return code.trim().toUpperCase();
    }
}
