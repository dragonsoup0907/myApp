package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    boolean existsByEmployeeNo(String employeeNo);

    boolean existsByEmail(String email);

    Optional<Member> findByEmployeeNo(String employeeNo);

    // 관리자 수 (마지막 관리자 해제 방지)
    long countByAdmin(boolean admin);
}