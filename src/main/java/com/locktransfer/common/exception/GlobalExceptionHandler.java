package com.locktransfer.common.exception;

import com.locktransfer.common.api.R;
import com.locktransfer.common.api.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    @ResponseStatus(HttpStatus.OK)
    public R<Void> handleBiz(BizException ex, HttpServletRequest request) {
        log.warn("biz error, uri={}, code={}, msg={}", request.getRequestURI(),
                ex.getResultCode().getCode(), ex.getMessage());
        return R.fail(ex.getResultCode(), ex.getMessage());
    }

    @ExceptionHandler(LockAcquireException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public R<Void> handleLock(LockAcquireException ex, HttpServletRequest request) {
        log.warn("lock acquire failed, uri={}, scene={}, keys={}",
                request.getRequestURI(), ex.getScene(), ex.getLockKeys());
        return R.fail(ResultCode.LOCK_ACQUIRE_FAILED);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<Void> handleValid(Exception ex) {
        FieldError fieldError = ex instanceof MethodArgumentNotValidException manv
                ? manv.getBindingResult().getFieldError()
                : ((BindException) ex).getBindingResult().getFieldError();
        String message = fieldError == null ? ResultCode.BAD_REQUEST.getMessage()
                : fieldError.getField() + " " + fieldError.getDefaultMessage();
        return R.fail(ResultCode.BAD_REQUEST, message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<Void> handleConstraint(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("; "));
        return R.fail(ResultCode.BAD_REQUEST, message);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpRequestMethodNotSupportedException.class,
            IllegalArgumentException.class
    })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<Void> handleBadRequest(Exception ex, HttpServletRequest request) {
        log.warn("bad request, uri={}, msg={}", request.getRequestURI(), ex.getMessage());
        return R.fail(ResultCode.BAD_REQUEST);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.OK)
    public R<Void> handleDuplicate(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("data integrity violation, uri={}", request.getRequestURI());
        return R.fail(ResultCode.IDEMPOTENT_CONFLICT);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public R<Void> handleUnknown(Exception ex, HttpServletRequest request) {
        log.error("unexpected error, uri={}", request.getRequestURI(), ex);
        return R.fail(ResultCode.SYSTEM_ERROR);
    }
}
