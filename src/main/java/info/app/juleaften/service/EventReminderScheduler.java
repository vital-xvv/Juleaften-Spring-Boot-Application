package info.app.juleaften.service;

import info.app.juleaften.model.Event;
import info.app.juleaften.model.User;
import info.app.juleaften.model.UserProfile;
import info.app.juleaften.model.dictionary.VisitStatus;
import info.app.juleaften.notification.EmailNotificationService;
import info.app.juleaften.repository.EventRepository;
import info.app.juleaften.repository.VisitRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Component
public class EventReminderScheduler {
    private static final Logger LOGGER = LoggerFactory.getLogger(EventReminderScheduler.class);
    private static final DateTimeFormatter EVENT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy 'at' HH:mm XXX", Locale.ENGLISH);

    private final EventRepository eventRepository;
    private final VisitRepository visitRepository;
    private final EmailNotificationService emailNotificationService;
    private final TemplateEngine templateEngine;
    private final Clock clock;

    public EventReminderScheduler(EventRepository eventRepository,
                                  VisitRepository visitRepository,
                                  EmailNotificationService emailNotificationService,
                                  TemplateEngine templateEngine,
                                  Clock clock) {
        this.eventRepository = eventRepository;
        this.visitRepository = visitRepository;
        this.emailNotificationService = emailNotificationService;
        this.templateEngine = templateEngine;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${event.reminder.poll-interval:60000}")
    public void sendUpcomingEventReminders() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Event> upcomingEvents = eventRepository
                .findByPreEventReminderSentFalseAndEventStartsAtAfterAndEventStartsAtLessThanEqual(
                        now, now.plusHours(5));

        for (Event event : upcomingEvents) {
            sendReminderForEvent(event);
        }
    }

    private void sendReminderForEvent(Event event) {
        List<UserProfile> profiles = visitRepository.findVerifiedRegisteredProfilesByEventId(
                event.getId(), VisitStatus.REGISTERED);

        if (eventRepository.claimPreEventReminder(event.getId()) == 0) {
            return;
        }

        try {
            String eventDateTime = event.getEventStartsAt().format(EVENT_DATE_FORMAT);
            for (UserProfile profile : profiles) {
                User user = profile.getUser();
                Context context = new Context(Locale.ENGLISH);
                context.setVariable("recipientName", user.getFirstName());
                context.setVariable("eventName", event.getName());
                context.setVariable("eventDescription", event.getDescription());
                context.setVariable("eventDateTime", eventDateTime);

                String htmlContent = templateEngine.process("email_templates/event_reminder", context);
                String textContent = """
                        Hello %s,

                        A friendly reminder that %s starts in 5 hours.
                        %s
                        Start time: %s

                        You received this message because you have a confirmed registration.
                        """.formatted(user.getFirstName(), event.getName(),
                        event.getDescription() == null ? "" : event.getDescription(), eventDateTime);

                emailNotificationService.sendHtmlAndTextMessage(
                        user.getEmail(), "Reminder: " + event.getName() + " starts in 5 hours",
                        textContent, htmlContent);
            }
        } catch (RuntimeException e) {
            LOGGER.error("Failed to send pre-event reminders for event {}; it will be retried",
                    event.getName(), e);
            eventRepository.releasePreEventReminder(event.getId());
            throw e;
        }

        LOGGER.info("Sent pre-event reminders to {} registered attendees of event {}",
                profiles.size(), event.getName());
    }
}
