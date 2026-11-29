package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.DeletionLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface DeletionLogRepository extends JpaRepository<DeletionLog, Long> {

    // 최근 활동에 섞을 삭제 기록: before 이전(같은 시각 포함) 것을 최신순으로
    @Query("""
            select d from DeletionLog d join fetch d.deletedBy
            where d.space.id = :spaceId and d.deletedAt <= :before
            order by d.deletedAt desc, d.id desc
            """)
    List<DeletionLog> findRecent(@Param("spaceId") Long spaceId, @Param("before") LocalDateTime before,
                                 Pageable pageable);

    @Modifying // 한 건씩 조회해서 지우지 않고 delete 쿼리 한 번으로 지운다
    @Query("delete from DeletionLog d where d.space.id = :spaceId")
    void deleteBySpaceId(@Param("spaceId") Long spaceId);
}
