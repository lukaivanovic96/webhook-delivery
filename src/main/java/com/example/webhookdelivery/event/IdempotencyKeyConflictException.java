package com.example.webhookdelivery.event;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** The idempotency key was already used for a request with a different body. */
public class IdempotencyKeyConflictException extends ErrorResponseException {

    public IdempotencyKeyConflictException(String idempotencyKey) {
        super(HttpStatus.CONFLICT, problem(idempotencyKey), null);
    }

    private static ProblemDetail problem(String idempotencyKey) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Idempotency key '" + idempotencyKey + "' was already used with a different request body");
        problem.setTitle("Idempotency key reused");
        return problem;
    }
}
