package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Epic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EpicRepository extends JpaRepository<Epic, Long> {

    // 에픽 목록: 이름 검색(없으면 전체), 이름순
    @Query("""
            select e from Epic e
            where e.space.id = :spaceId
              and (:keyword is null or e.name like concat('%', :keyword, '%'))
            order by e.name
            """)
    List<Epic> search(@Param("spaceId") Long spaceId, @Param("keyword") String keyword);

    boolean existsBySpaceIdAndName(Long spaceId, String name);

    Optional<Epic> findBySpaceIdAndName(Long spaceId, String name);

    // 수정·삭제: 스페이스를 함께 가져옴 (권한 확인용)
    @Query("select e from Epic e join fetch e.space where e.id = :id")
    Optional<Epic> findWithSpaceById(@Param("id") Long id);

    long countBySpaceId(Long spaceId);

    @Modifying
    @Query("delete from Epic e where e.space.id = :spaceId")
    void deleteBySpaceId(@Param("spaceId") Long spaceId);
}
