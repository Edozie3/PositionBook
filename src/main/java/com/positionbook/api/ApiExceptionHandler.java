package com.positionbook.api;

import com.positionbook.service.EventNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  /** A cancel referred to an id with no trade. */
  @ExceptionHandler(EventNotFoundException.class)
  public ProblemDetail handleEventNotFound(EventNotFoundException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
  }

  /** Applying the event would overflow the position's quantity. */
  @ExceptionHandler(ArithmeticException.class)
  public ProblemDetail handleOverflow(ArithmeticException e) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.UNPROCESSABLE_CONTENT, "The position's quantity would overflow");
  }
}
