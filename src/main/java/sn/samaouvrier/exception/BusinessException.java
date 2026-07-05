package sn.samaouvrier.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception métier : action impossible selon les règles du domaine.
 * Ex : accepter une proposition sur une demande déjà fermée.
 */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(String message) {
        super(message);
        this.status = HttpStatus.UNPROCESSABLE_ENTITY;
    }

    public BusinessException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
