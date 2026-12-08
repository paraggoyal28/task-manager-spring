package com.paragcode.taskmanager.error;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.mock;

public class GlobalExceptionHandlerTest {
  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  @Test
  void validationErrorsReturnBadRequestAndKeepFirstMessagePerField() {
    var binding = new BeanPropertyBindingResult(new Object(), "request");
    binding.addError(new FieldError(
      "request", "latitude", null, false, null, null, "First error"
    ));
    binding.addError(new FieldError(
      "request", "latitude", null, false, null, null, "Second error"
    ));
    var exception = new MethodArgumentNotValidException(
      mock(MethodParameter.class), binding
    );
    var response = handler.handleValidation(exception);
    assertEquals(400, response.getStatusCode().value());
    Assertions.assertNotNull(response.getBody());
    assertEquals("First error", response.getBody().errors().get("latitude"));
  }

  @Test
  void malformedRequestReturnsBadRequest() {
    var exception = new HttpMessageNotReadableException(
      "Invalid Body", mock(HttpInputMessage.class)
    );
    var response = handler.handleUnreadableJson(exception);
    assertEquals(400, response.getStatusCode().value());
    assertEquals("Malformed Request", response.getBody().error());
  }

  @Test
  void missingRecordUsesExceptionMessageOrFallback() {
    var withMessage = handler.handleNotFound(
      new NoSuchElementException("Vehicle Not Found")
    );
    var withoutMessage = handler.handleNotFound(new NoSuchElementException());
    assertEquals(404, withMessage.getStatusCode().value());
    assertEquals("Vehicle Not Found", withMessage.getBody().message());;
    assertEquals("Requested resource not found", withoutMessage.getBody().message());
  }

  @Test
  void illegalArgumentUsesExceptionMessageOrFallback() {
    var withMessage = handler.handleIllegalException(
               new IllegalArgumentException("Invalid date range")
       );
    var withoutMessage = handler.handleIllegalException(new IllegalArgumentException());
    assertEquals(400, withMessage.getStatusCode().value());
    assertEquals("Invalid date range", withMessage.getBody().message());
    assertEquals("Bad Request", withoutMessage.getBody().message());
  }

  @Test
  void duplicateRegistrationReturnsConflict() {
    var withMessage = handler.handleDuplicateRegistrationNumberException(
            new DuplicateRegistrationNumberException("Registration already used")
    );
    var withoutMessage = handler.handleDuplicateRegistrationNumberException(
            new DuplicateRegistrationNumberException(null)
    );
    assertEquals(409, withMessage.getStatusCode().value());
    assertEquals("Registration already used", withMessage.getBody().message());
    assertEquals("Duplicate Registration Number", withoutMessage.getBody().message());
  }
}
