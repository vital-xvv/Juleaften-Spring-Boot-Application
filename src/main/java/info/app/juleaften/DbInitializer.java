package info.app.juleaften;

import info.app.juleaften.model.Event;
import info.app.juleaften.repository.EventRepository;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class DbInitializer implements CommandLineRunner {
    private final EventRepository eventRepository;

    public DbInitializer(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public void run(String @NonNull ... args) {
        //Create default event
        String defaultEventName = "Juleaften";
        if (eventRepository.findByName(defaultEventName).isEmpty()) {
            Event event = new Event();
            event.setCapacity(50);
            event.setName(defaultEventName);
            event.setDescription("Heart-warming gathering for ukraininas in FriKirken.");
            event.setRegistrationEndsAt(OffsetDateTime.parse("2026-12-13T00:00:00+01:00"));
            event.setRegistrationEndsAt(OffsetDateTime.parse("2026-12-13T16:00:00+01:00"));
            eventRepository.save(event);
        }

    }
}
