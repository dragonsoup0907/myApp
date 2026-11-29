package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.SpaceMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SpaceMemberRepository extends JpaRepository<SpaceMember, Long> {

    boolean existsBySpaceIdAndMemberId(Long spaceId, Long memberId);

    Optional<SpaceMember> findBySpaceIdAndMemberId(Long spaceId, Long memberId);

    // 멤버 목록: 회원을 함께 가져옴, 이름순
    @Query("select sm from SpaceMember sm join fetch sm.member m where sm.space.id = :spaceId order by m.name, m.id")
    List<SpaceMember> findWithMemberBySpaceId(@Param("spaceId") Long spaceId);

    // 현재 멤버 id 목록 ("(나감)" 표시에 쓴다)
    @Query("select sm.member.id from SpaceMember sm where sm.space.id = :spaceId")
    List<Long> findMemberIdsBySpaceId(@Param("spaceId") Long spaceId);

    // 스페이스별 멤버 수
    @Query("""
            select new com.inzent.taskhistory.repository.IdCount(sm.space.id, count(sm))
            from SpaceMember sm where sm.space.id in :spaceIds group by sm.space.id
            """)
    List<IdCount> countBySpaceIds(@Param("spaceIds") Collection<Long> spaceIds);

    @Modifying // 한 건씩 조회해서 지우지 않고 delete 쿼리 한 번으로 지운다
    @Query("delete from SpaceMember sm where sm.space.id = :spaceId")
    void deleteBySpaceId(@Param("spaceId") Long spaceId);
}
