package com.zjgsu.scy.boardgame.repository;

import com.zjgsu.scy.boardgame.model.Boardgame;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface BoardgameRepository
        extends JpaRepository<Boardgame, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Boardgame b where b.id = :id")
    Optional<Boardgame> findForUpdate(@Param("id") Long id);
}
