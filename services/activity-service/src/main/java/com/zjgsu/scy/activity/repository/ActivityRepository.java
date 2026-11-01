package com.zjgsu.scy.activity.repository;
import com.zjgsu.scy.activity.model.Activity;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface ActivityRepository extends JpaRepository<Activity,Long>{
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select a from Activity a where a.id=:id")
    Optional<Activity> lockById(@org.springframework.data.repository.query.Param("id") Long id);
}
