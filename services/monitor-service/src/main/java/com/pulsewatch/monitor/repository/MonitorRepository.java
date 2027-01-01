package com.pulsewatch.monitor.repository;

import com.pulsewatch.monitor.domain.Monitor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MonitorRepository extends JpaRepository<Monitor, UUID> {

    List<Monitor> findAllByWorkspaceIdOrderByCreatedAtDesc(UUID workspaceId);

    Optional<Monitor> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    @Query(value = """
            SELECT * FROM monitors
            WHERE enabled = TRUE AND next_check_at <= :now
            ORDER BY next_check_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<Monitor> findDueMonitorsForUpdate(@Param("now") Instant now, @Param("limit") int limit);
}
