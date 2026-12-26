package com.elementaryschool.graduation_album.repository;

import com.elementaryschool.graduation_album.domain.Classroom;
import com.elementaryschool.graduation_album.domain.Student;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    
    @Override
    @EntityGraph(attributePaths = {"classroom"})
    List<Student> findAll();
    
    @Override
    @EntityGraph(attributePaths = {"classroom"})
    Optional<Student> findById(Long id);
    
    @EntityGraph(attributePaths = {"classroom"})
    List<Student> findAllByClassroomOrderByNameAsc(Classroom classroom);

    boolean existsByClassroomAndName(Classroom classroom, String name);

    boolean existsByClassroomAndNameAndIdNot(Classroom classroom, String name, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select student from Student student where student.id = :id")
    Optional<Student> lockById(@Param("id") Long id);

}


