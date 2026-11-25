package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Member;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, Long> {
}