package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    boolean existsByEmployeeNo(String employeeNo);

    boolean existsByEmail(String email);

    Optional<Member> findByEmployeeNo(String employeeNo);
}