package info.app.juleaften.repository;

import info.app.juleaften.model.Visit;
import info.app.juleaften.model.UserProfile;
import info.app.juleaften.model.dictionary.VisitStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VisitRepository extends JpaRepository<Visit, Long> {
    Optional<Visit> findByEventNameAndUserProfile_User_Email(String eventName, String email);
    List<Visit> findVisitByUserProfile_User_EmailAndStatusNotOrderByIdAscCreatedAtAsc
            (String userProfileUserEmail, VisitStatus status);

    @Query("""
            select distinct profile
            from Visit v
            join v.userProfile profile
            join fetch profile.user
            where v.event.id = :eventId
              and v.status = :status
              and profile.verified = true
              and profile.active = true
            """)
    List<UserProfile> findVerifiedRegisteredProfilesByEventId(
            @Param("eventId") Long eventId, @Param("status") VisitStatus status);
}
