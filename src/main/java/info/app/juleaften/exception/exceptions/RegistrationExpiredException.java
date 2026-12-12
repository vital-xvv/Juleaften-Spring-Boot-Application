package info.app.juleaften.exception.exceptions;

import info.app.juleaften.exception.ExceptionCode;
import info.app.juleaften.exception.ExceptionCodeAware;
import info.app.juleaften.model.Event;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public class RegistrationExpiredException extends RuntimeException implements ExceptionCodeAware {
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm z (VV, xxx)");

    @Override
    public ExceptionCode getExceptionCode() {
        return ExceptionCode.REGISTRATION_EXPIRED;
    }

    public RegistrationExpiredException(Event event) {
        ZonedDateTime danish = event.getRegistrationEndsAt().atZoneSameInstant(ZoneId.of("Europe/Copenhagen"));
        super("Registration for event %s expired at %s.".formatted(event.getName(), danish.format(formatter)));
    }
}
