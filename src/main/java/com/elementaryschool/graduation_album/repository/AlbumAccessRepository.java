package com.elementaryschool.graduation_album.repository;

import com.elementaryschool.graduation_album.domain.AlbumAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;

public interface AlbumAccessRepository extends JpaRepository<AlbumAccess, Long> {

    boolean existsByUser_IdAndClassroom_ClassNum(Long userId, int classNum);

    boolean existsByUser_IdAndClassroom_Id(Long userId, Long classroomId);

    @EntityGraph(attributePaths = "classroom")
    List<AlbumAccess> findAllByUser_IdOrderByClassroom_ClassNumAsc(Long userId);
}
