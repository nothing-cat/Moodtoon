package com.moodtoon.common;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiErrorHandler extends ResponseEntityExceptionHandler {
    private static final String SERVER_ERROR = "서버에서 요청을 처리하지 못했습니다.";

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Object> status(ResponseStatusException exception, WebRequest request) {
        return handleExceptionInternal(exception, null, exception.getHeaders(), exception.getStatusCode(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> conflict(DataIntegrityViolationException exception, WebRequest request) {
        return handleExceptionInternal(exception, null, HttpHeaders.EMPTY, HttpStatus.CONFLICT, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> unexpected(Exception exception, WebRequest request) {
        return handleExceptionInternal(exception, null, HttpHeaders.EMPTY, HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = "요청을 처리하지 못했습니다.";
        if (status.is5xxServerError()) {
            logger.error("API request failed (" + status.value() + ")", exception);
            message = SERVER_ERROR;
        } else if (exception instanceof ResponseStatusException response && response.getReason() != null) {
            message = response.getReason();
        } else if (exception instanceof DataIntegrityViolationException) {
            message = "중복되거나 유효하지 않은 데이터입니다.";
        } else if (status.value() == HttpStatus.BAD_REQUEST.value()) {
            message = "입력값을 확인하세요.";
        } else if (status.value() == 413) {
            message = "첨부 용량을 초과했습니다. 이미지는 장당 2MB, 최대 3장까지 가능합니다.";
        }
        return super.handleExceptionInternal(exception, new ApiError(message), headers, status, request);
    }
}
