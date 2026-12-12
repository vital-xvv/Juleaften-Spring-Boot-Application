package info.app.juleaften.repository;

import info.app.juleaften.model.Event;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    Optional<Event> findByName(String name);

    List<Event> findByPreEventReminderSentFalseAndEventStartsAtAfterAndEventStartsAtLessThanEqual(
            OffsetDateTime now, OffsetDateTime reminderCutoff);

    @Modifying
    @Transactional
    @Query("update Event e set e.preEventReminderSent = true where e.id = :eventId and e.preEventReminderSent = false")
    int claimPreEventReminder(@Param("eventId") Long eventId);

    @Modifying
    @Transactional
    @Query("update Event e set e.preEventReminderSent = false where e.id = :eventId and e.preEventReminderSent = true")
    void releasePreEventReminder(@Param("eventId") Long eventId);
}
