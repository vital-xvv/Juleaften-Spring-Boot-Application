package info.app.juleaften.service;

import info.app.juleaften.model.Event;
import info.app.juleaften.model.User;
import info.app.juleaften.model.UserProfile;
import info.app.juleaften.model.dictionary.VisitStatus;
import info.app.juleaften.notification.EmailNotificationService;
import info.app.juleaften.repository.EventRepository;
import info.app.juleaften.repository.VisitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.templatemode.TemplateMode;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.contains;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventReminderSchedulerTest {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-12T12:00:00Z");

    @Mock
    private EventRepository eventRepository;
    @Mock
    private VisitRepository visitRepository;
    @Mock
    private EmailNotificationService emailNotificationService;

    private EventReminderScheduler scheduler;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);
        scheduler = new EventReminderScheduler(
                eventRepository, visitRepository, emailNotificationService, templateEngine, clock);
    }

    @Test
    void sendsReminderForEligibleProfilesWithinFiveHours() {
        Event event = new Event();
        event.setId(7L);
        event.setName("Juleaften");
        event.setDescription("Dinner and gathering");
        event.setEventStartsAt(OffsetDateTime.parse("2026-12-12T16:30:00+01:00"));

        User user = new User("Ada", "Lovelace", "ada@example.com");
        UserProfile profile = new UserProfile();
        profile.setUser(user);

        when(eventRepository
                .findByPreEventReminderSentFalseAndEventStartsAtAfterAndEventStartsAtLessThanEqual(
                        NOW, NOW.plusHours(5)))
                .thenReturn(List.of(event));
        when(visitRepository.findVerifiedRegisteredProfilesByEventId(7L, VisitStatus.REGISTERED))
                .thenReturn(List.of(profile));
        when(eventRepository.claimPreEventReminder(7L)).thenReturn(1);

        scheduler.sendUpcomingEventReminders();

        org.mockito.ArgumentCaptor<String> htmlCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(emailNotificationService).sendHtmlAndTextMessage(
                eq("ada@example.com"),
                eq("Reminder: Juleaften starts in 5 hours"),
                contains("Dinner and gathering"),
                htmlCaptor.capture());
        assertTrue(htmlCaptor.getValue().contains("Juleaften"));
        assertTrue(htmlCaptor.getValue().contains("Saturday, 12 December 2026 at 16:30 +01:00"));
    }

    @Test
    void doesNotSendWhenAnotherSchedulerInstanceAlreadyClaimedEvent() {
        Event event = new Event();
        event.setId(7L);
        event.setEventStartsAt(OffsetDateTime.parse("2026-12-12T16:30:00+01:00"));
        when(eventRepository
                .findByPreEventReminderSentFalseAndEventStartsAtAfterAndEventStartsAtLessThanEqual(
                        NOW, NOW.plusHours(5)))
                .thenReturn(List.of(event));
        when(visitRepository.findVerifiedRegisteredProfilesByEventId(7L, VisitStatus.REGISTERED))
                .thenReturn(List.of(new UserProfile()));
        when(eventRepository.claimPreEventReminder(7L)).thenReturn(0);

        scheduler.sendUpcomingEventReminders();

        verifyNoInteractions(emailNotificationService);
    }

    @Test
    void doesNotLoadRecipientsWhenThereAreNoUpcomingEvents() {
        when(eventRepository
                .findByPreEventReminderSentFalseAndEventStartsAtAfterAndEventStartsAtLessThanEqual(
                        NOW, NOW.plusHours(5)))
                .thenReturn(List.of());

        scheduler.sendUpcomingEventReminders();

        verifyNoInteractions(visitRepository, emailNotificationService);
    }

    @Test
    void releasesEventClaimWhenEmailSendingFailsSoItCanBeRetried() {
        Event event = new Event();
        event.setId(7L);
        event.setName("Juleaften");
        event.setEventStartsAt(OffsetDateTime.parse("2026-12-12T16:30:00+01:00"));

        UserProfile profile = new UserProfile();
        profile.setUser(new User("Ada", "Lovelace", "ada@example.com"));
        when(eventRepository
                .findByPreEventReminderSentFalseAndEventStartsAtAfterAndEventStartsAtLessThanEqual(
                        NOW, NOW.plusHours(5)))
                .thenReturn(List.of(event));
        when(visitRepository.findVerifiedRegisteredProfilesByEventId(7L, VisitStatus.REGISTERED))
                .thenReturn(List.of(profile));
        when(eventRepository.claimPreEventReminder(7L)).thenReturn(1);
        doThrow(new IllegalStateException("SMTP unavailable"))
                .when(emailNotificationService)
                .sendHtmlAndTextMessage(anyString(), anyString(), anyString(), anyString());

        assertThrows(IllegalStateException.class, scheduler::sendUpcomingEventReminders);

        verify(eventRepository).releasePreEventReminder(7L);
    }
}
