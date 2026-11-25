package com.inzent.taskhistory.common;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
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

import java.util.List;

// 모든 예외를 여기서 처리한다. URL이 /api/로 시작하면 JSON, 아니면 에러 화면 (I-14)
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Object handleBusiness(BusinessException e, HttpServletRequest request) {
        return respond(request, e.getErrorCode(), null);
    }

    // @Valid 검증 실패: 항목별 오류를 errors에 담는다
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidation(MethodArgumentNotValidException e, HttpServletRequest request) {
        List<ErrorResponse.FieldError> errors = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ErrorResponse.FieldError(fe.getField(), fe.getDefaultMessage()))
                .toList();
        return respond(request, ErrorCode.VALIDATION_FAILED, errors);
    }

    // JSON 형식 오류, 잘못된 타입이나 enum 값, 필수 파라미터 누락
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, HandlerMethodValidationException.class})
    public Object handleBadRequest(HttpServletRequest request) {
        return respond(request, ErrorCode.VALIDATION_FAILED, null);
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public Object handleNotFound(HttpServletRequest request) {
        return respond(request, ErrorCode.NOT_FOUND, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Object handleMethodNotAllowed(HttpServletRequest request) {
        return respond(request, ErrorCode.METHOD_NOT_ALLOWED, null);
    }

    @ExceptionHandler(Exception.class)
    public Object handleException(Exception e, HttpServletRequest request) {
        log.error("처리하지 못한 예외", e);
        return respond(request, ErrorCode.INTERNAL_ERROR, null);
    }

    private Object respond(HttpServletRequest request, ErrorCode errorCode, List<ErrorResponse.FieldError> errors) {
        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
            return ResponseEntity.status(errorCode.getStatus()).body(ErrorResponse.of(errorCode, errors));
        }
        ModelAndView mav = new ModelAndView("error");
        mav.setStatus(errorCode.getStatus());
        mav.addObject("message", errorCode.getMessage());
        return mav;
    }
}