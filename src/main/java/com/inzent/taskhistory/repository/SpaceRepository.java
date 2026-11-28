package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Space;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SpaceRepository extends JpaRepository<Space, Long> {

    // 내가 멤버인 스페이스, 주인을 함께 가져옴, 이름순
    @Query("""
            select s from SpaceMember sm join sm.space s join fetch s.owner
            where sm.member.id = :memberId
            order by s.name
            """)
    List<Space> findByMemberId(@Param("memberId") Long memberId);

    // 상세: 주인을 함께 가져옴
    @Query("select s from Space s join fetch s.owner where s.id = :id")
    Optional<Space> findWithOwnerById(@Param("id") Long id);
}
