package com.inzent.taskhistory.common;

import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.ArrayList;
import java.util.List;


@Slf4j
@ControllerAdvice // 모든 컨트롤러에 예외처리
public class GlobalExceptionHandler {
    
    // 예상된 업무 에러 처리
    @ExceptionHandler(BusinessException.class)
    public Object handleBusiness(BusinessException e, HttpServletRequest request) {
        return respond(request, e.getErrorCode(), null);
    }

    // 다른 사람이 같은 업무를 먼저 바꾼 경우 (JPA 버전 확인 실패)
    @ExceptionHandler({ObjectOptimisticLockingFailureException.class, OptimisticLockException.class})
    public Object handleConflict(HttpServletRequest request) {
        return respond(request, ErrorCode.TASK_CONFLICT, null);
    }

    // @Valid 입력값 검증 실패 처리
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidation(MethodArgumentNotValidException e, HttpServletRequest request) {
        List<ErrorResponse.FieldError> errors = new ArrayList<>();
        for (FieldError fe : e.getBindingResult().getFieldErrors()) {
            errors.add(new ErrorResponse.FieldError(fe.getField(), fe.getDefaultMessage()));
        }
        return respond(request, ErrorCode.VALIDATION_FAILED, errors);
    }

    // JSON 형식 오류, 잘못된 타입이나 enum 값, 필수 파라미터 누락
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, HandlerMethodValidationException.class})
    public Object handleBadRequest(HttpServletRequest request) {
        return respond(request, ErrorCode.VALIDATION_FAILED, null);
    }

    // 잘못된 URL 에러 처리
    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public Object handleNotFound(HttpServletRequest request) {
        return respond(request, ErrorCode.NOT_FOUND, null);
    }
    
    // 잘못된 HTTP 메서드 처리
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Object handleMethodNotAllowed(HttpServletRequest request) {
        return respond(request, ErrorCode.METHOD_NOT_ALLOWED, null);
    }
    
    // 그 외 모든 예외 처리
    @ExceptionHandler(Exception.class)
    public Object handleException(Exception e, HttpServletRequest request) {
        log.error("처리하지 못한 예외", e);
        return respond(request, ErrorCode.INTERNAL_ERROR, null);
    }
    
    // 요청 종류별 응답
    private Object respond(HttpServletRequest request, ErrorCode errorCode, List<ErrorResponse.FieldError> errors) {
        // api 요청이면 에러코드 return
        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
            return ResponseEntity.status(errorCode.getStatus()).body(ErrorResponse.of(errorCode, errors));
        }

        // 페이지 요청이면 에러페이지 return
        ModelAndView mav = new ModelAndView("error");
        mav.setStatus(errorCode.getStatus());
        mav.addObject("message", errorCode.getMessage());
        return mav;
    }
}