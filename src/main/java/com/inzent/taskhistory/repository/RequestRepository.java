package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Request;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestRepository extends JpaRepository<Request, Long> {
}