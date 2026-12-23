package com.eventhub.it;

import com.eventhub.event.entity.Event;
import com.eventhub.user.entity.User;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class SchedulerIT extends IntegrationTestBase {

    @Test
    void expiredHoldGoesToNextInLine() throws Exception {
        Event event = event(100_000, 1);
        String holder = register(attendee(), event);
        String waiting = register(attendee(), event);
        advance(Duration.ofHours(48));
        runJobs();
        assertThat(statusOf(holder)).isEqualTo("EXPIRED");
        assertThat(statusOf(waiting)).isEqualTo("PENDING_PAYMENT");
        await().untilAsserted(() -> {
            assertThat(emails.ofType("EM-06")).hasSize(1);
            assertThat(emails.ofType("EM-05")).hasSize(1);
        });
    }

    @Test
    void eventLifecycleAndNoShow() throws Exception {
        Event event = event(0, 5);
        String absent = register(attendee(), event);
        String present = register(attendee(), event);
        goTo(event.getStartAt());
        runJobs();
        assertThat(eventStatus(event)).isEqualTo("ONGOING");
        post("/checkin/events/" + event.getId() + "/scan", staff, "{\"code\":\"" + present + "\"}").ok();
        goTo(event.getEndAt());
        runJobs();
        assertThat(eventStatus(event)).isEqualTo("COMPLETED");
        assertThat(statusOf(absent)).isEqualTo("NO_SHOW");
        assertThat(statusOf(present)).isEqualTo("CHECKED_IN");
        runJobs();
        assertThat(count("SELECT COUNT(*) FROM reputation_logs")).as("chạy lại không trừ điểm lần hai").isEqualTo(1);
    }

    @Test
    void thirdNoShowWithin90DaysBlocksFreeRegistration() throws Exception {
        User user = attendee();
        for (int i = 1; i <= 3; i++) {
            Event event = event(0, 5);
            register(user, event);
            goTo(event.getEndAt());
            runJobs();
            LocalDate until = users.findById(user.getId()).orElseThrow().getBlockedUntil();
            if (i < 3) {
                assertThat(until).isNull();
            } else {
                assertThat(until).isEqualTo(LocalDate.now(clock).plusDays(30));
            }
        }
        assertThat(users.findById(user.getId()).orElseThrow().getReputationPoint()).isEqualTo(-3);
        await().untilAsserted(() -> assertThat(emails.ofType("EM-11")).hasSize(1));
        patch("/admin/users/" + user.getId() + "/unblock-registration", admin, null).ok();
        assertThat(users.findById(user.getId()).orElseThrow().getBlockedUntil()).isNull();
    }

    @Test
    void remindersAreSentOncePerMarkAndRetriedAfterFailure() throws Exception {
        Event event = event(0, 5, e -> e.setReminderHours2(2));
        register(attendee(), event);
        runJobs();
        assertThat(emails.ofType("EM-07")).isEmpty();
        goTo(event.getStartAt().minus(24, ChronoUnit.HOURS));
        emails.setFailing(true);
        runJobs();
        assertThat(count("SELECT COUNT(*) FROM email_logs WHERE email_type='EM-07' AND send_status='FAILED'"))
                .isEqualTo(1);
        emails.setFailing(false);
        runJobs();
        runJobs();
        assertThat(emails.ofType("EM-07")).hasSize(1);
        goTo(event.getStartAt().minus(2, ChronoUnit.HOURS));
        runJobs();
        runJobs();
        assertThat(emails.ofType("EM-07")).hasSize(2);
    }

    @Test
    void rescheduledEventIsRemindedAgain() throws Exception {
        Event event = event(0, 5);
        register(attendee(), event);
        goTo(event.getStartAt().minus(24, ChronoUnit.HOURS));
        runJobs();
        assertThat(emails.ofType("EM-07")).hasSize(1);
        Instant newStart = event.getStartAt().plus(7, ChronoUnit.DAYS);
        put("/admin/events/" + event.getId(), admin,
                Map.of("startAt", newStart.toString(), "endAt", newStart.plus(2, ChronoUnit.HOURS).toString())).ok();
        runJobs();
        assertThat(emails.ofType("EM-07")).hasSize(1);
        goTo(newStart.minus(24, ChronoUnit.HOURS));
        runJobs();
        assertThat(emails.ofType("EM-07")).hasSize(2);
    }

    @Test
    void lateRegistrationGetsSingleReminder() throws Exception {
        Event event = event(0, 5, e -> e.setReminderHours2(2));
        goTo(event.getStartAt().minus(1, ChronoUnit.HOURS));
        register(attendee(), event);
        runJobs();
        runJobs();
        assertThat(emails.ofType("EM-07")).hasSize(1);
    }
}
