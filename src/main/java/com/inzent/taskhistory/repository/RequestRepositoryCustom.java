package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Request;
import com.inzent.taskhistory.dto.RequestSearchCondition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface RequestRepositoryCustom {

    Page<Request> search(RequestSearchCondition condition, Pageable pageable);
}