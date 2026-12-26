package com.elementaryschool.graduation_album.repository;

import com.elementaryschool.graduation_album.domain.Invitation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    Optional<Invitation> findByCode(String code);

    boolean existsByCode(String code);

    @EntityGraph(attributePaths = "classroom")
    List<Invitation> findAllByOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select invitation from Invitation invitation join fetch invitation.classroom where invitation.code = :code")
    Optional<Invitation> lockByCode(@Param("code") String code);
}
