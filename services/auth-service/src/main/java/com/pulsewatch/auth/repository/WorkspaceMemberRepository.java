package com.pulsewatch.auth.repository;

import com.pulsewatch.auth.domain.WorkspaceMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface WorkspaceMemberRepository extends JpaRepository<WorkspaceMember, UUID> {

    @Query("select wm from WorkspaceMember wm join fetch wm.workspace where wm.user.id = :userId order by wm.createdAt asc")
    List<WorkspaceMember> findAllWithWorkspaceByUserId(@Param("userId") UUID userId);
}
