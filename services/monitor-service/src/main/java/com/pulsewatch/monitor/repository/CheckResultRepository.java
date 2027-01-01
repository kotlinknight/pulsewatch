package com.pulsewatch.monitor.repository;

import com.pulsewatch.monitor.domain.CheckResult;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CheckResultRepository extends JpaRepository<CheckResult, UUID> {

    List<CheckResult> findByMonitorIdOrderByCheckedAtDesc(UUID monitorId, Pageable pageable);

    List<CheckResult> findByMonitorIdAndCheckedAtGreaterThanEqualOrderByCheckedAtAsc(UUID monitorId, Instant since);
}
