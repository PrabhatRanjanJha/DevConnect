package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    // Duplicate rule: one owner cannot have two projects with the same title (case-insensitive)
    boolean existsByProjectTitleIgnoreCaseAndProjectOwnerId(String projectTitle, Long ownerId);

    boolean existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(String projectTitle, Long ownerId, Long projectId);

    // DISTINCT avoids duplicate projects when joining the skills collection
    @Query("SELECT DISTINCT p FROM Project p JOIN p.skills s WHERE LOWER(s) = LOWER(:skill)")
    List<Project> findBySkill(@Param("skill") String skill);

    // Projects the developer owns OR is a member of
    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN p.members m " +
            "WHERE p.projectOwner.id = :developerId OR m.developer.id = :developerId")
    List<Project> findByDeveloperId(@Param("developerId") Long developerId);
}