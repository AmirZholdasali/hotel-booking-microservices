package com.hotelbooking.reservation.web;

import com.hotelbooking.reservation.application.ReservationConflictException;
import com.hotelbooking.reservation.application.ReservationNotFoundException;
import com.hotelbooking.reservation.application.RoomNotFoundException;
import com.hotelbooking.reservation.domain.ReservationCancellationException;
import com.hotelbooking.reservation.domain.RoomInactiveException;
import jakarta.persistence.OptimisticLockException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

@RestControllerAdvice(assignableTypes = {ReservationController.class, RoomController.class})
public class ReservationExceptionHandler {

    @ExceptionHandler({RoomNotFoundException.class, ReservationNotFoundException.class})
    public ProblemDetail handleNotFound(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({
            ReservationConflictException.class,
            RoomInactiveException.class,
            ReservationCancellationException.class
    })
    public ProblemDetail handleConflict(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, OptimisticLockException.class})
    public ProblemDetail handleConcurrentBooking() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Room changed during booking. Retry the request.");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleInvalidRequest(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDuplicateRoomNumber(DataIntegrityViolationException exception) {
        if (exception.getCause() instanceof ConstraintViolationException violation
                && "rooms_number_key".equals(violation.getConstraintName())) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Room number already exists");
        }

        throw exception;
    }
}