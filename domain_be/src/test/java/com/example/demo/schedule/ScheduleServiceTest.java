package com.example.demo.schedule;

import com.example.demo.account.entity.Member;
import com.example.demo.schedule.dto.ScheduleRequest;
import com.example.demo.schedule.dto.ScheduleResponse;
import com.example.demo.schedule.entity.Schedule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ScheduleServiceTest {

    private final ScheduleRepository scheduleRepository = mock(ScheduleRepository.class);
    private ScheduleService service;
    private Member yuna;

    @BeforeEach
    void setUp() {
        service = new ScheduleService(scheduleRepository);
        yuna = Member.createMember("yuna", "pw", "유나", "yuna@example.com");
        yuna.setId(7L);
    }

    private ScheduleRequest request(String title, String date) {
        ScheduleRequest request = new ScheduleRequest();
        request.setTitle(title);
        request.setStartDate(LocalDate.parse(date));
        return request;
    }

    private Schedule saved(long id, long memberId) {
        Schedule schedule = new Schedule();
        schedule.setId(id);
        schedule.setMemberId(memberId);
        schedule.setTitle("빵 굽기");
        schedule.setStartDate(LocalDate.parse("2026-12-06"));
        schedule.setEndDate(LocalDate.parse("2026-12-06"));
        return schedule;
    }

    @Test
    void 종료일을_비우면_하루_종일_일정으로_등록한다() {
        ScheduleResponse res = service.create(yuna, request("  제빵 수업 ", "2026-12-06"));

        ArgumentCaptor<Schedule> captor = ArgumentCaptor.forClass(Schedule.class);
        verify(scheduleRepository).insertSchedule(captor.capture());
        Schedule schedule = captor.getValue();
        assertThat(schedule.getMemberId()).isEqualTo(7L);
        assertThat(schedule.getTitle()).isEqualTo("제빵 수업");
        assertThat(schedule.getEndDate()).isEqualTo(LocalDate.parse("2026-12-06"));
        assertThat(schedule.getStartTime()).isNull();
        assertThat(schedule.getColor()).isEqualTo("primary");
        assertThat(res.getTitle()).isEqualTo("제빵 수업");
    }

    @Test
    void 시간과_여러_날_일정을_등록한다() {
        ScheduleRequest req = request("여행", "2026-12-24");
        req.setEndDate(LocalDate.parse("2026-12-26"));
        req.setStartTime(LocalTime.parse("18:00"));
        req.setEndTime(LocalTime.parse("09:00")); // 다른 날이면 종료 시간이 더 빨라도 된다
        req.setColor("success");

        service.create(yuna, req);

        ArgumentCaptor<Schedule> captor = ArgumentCaptor.forClass(Schedule.class);
        verify(scheduleRepository).insertSchedule(captor.capture());
        assertThat(captor.getValue().getColor()).isEqualTo("success");
        assertThat(captor.getValue().getEndTime()).isEqualTo(LocalTime.parse("09:00"));
    }

    @Test
    void 잘못된_값은_등록하지_않는다() {
        ScheduleRequest blank = request(" ", "2026-12-06");
        ScheduleRequest backwards = request("일정", "2026-12-06");
        backwards.setEndDate(LocalDate.parse("2026-12-05"));
        ScheduleRequest halfTime = request("일정", "2026-12-06");
        halfTime.setStartTime(LocalTime.parse("10:00"));
        ScheduleRequest timeBackwards = request("일정", "2026-12-06");
        timeBackwards.setStartTime(LocalTime.parse("10:00"));
        timeBackwards.setEndTime(LocalTime.parse("09:00"));
        ScheduleRequest noDate = new ScheduleRequest();
        noDate.setTitle("일정");

        for (ScheduleRequest req : List.of(blank, backwards, halfTime, timeBackwards, noDate)) {
            assertThatThrownBy(() -> service.create(yuna, req)).isInstanceOf(ResponseStatusException.class);
        }
        verify(scheduleRepository, never()).insertSchedule(any());
    }

    @Test
    void 모르는_색은_기본색으로_바꾼다() {
        ScheduleRequest req = request("일정", "2026-12-06");
        req.setColor("javascript:alert(1)");

        assertThat(service.create(yuna, req).getColor()).isEqualTo("primary");
    }

    @Test
    void 내_일정은_수정할_수_있다() {
        when(scheduleRepository.findById(3L)).thenReturn(saved(3L, 7L));

        ScheduleResponse res = service.update(yuna, 3L, request("케이크 주문", "2026-12-07"));

        assertThat(res.getTitle()).isEqualTo("케이크 주문");
        assertThat(res.getStartDate()).isEqualTo(LocalDate.parse("2026-12-07"));
        verify(scheduleRepository).updateSchedule(any());
    }

    @Test
    void 다른_회원의_일정은_수정도_삭제도_못한다() {
        when(scheduleRepository.findById(3L)).thenReturn(saved(3L, 99L));

        assertThatThrownBy(() -> service.update(yuna, 3L, request("몰래", "2026-12-07")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("일정이 없어요");
        assertThatThrownBy(() -> service.delete(yuna, 3L)).isInstanceOf(ResponseStatusException.class);
        verify(scheduleRepository, never()).updateSchedule(any());
        verify(scheduleRepository, never()).deleteById(anyLong());
    }

    @Test
    void 조회는_내_일정만_기간으로_찾는다() {
        when(scheduleRepository.findByMemberAndRange(7L, LocalDate.parse("2026-11-29"), LocalDate.parse("2027-01-09")))
                .thenReturn(List.of(saved(3L, 7L)));

        assertThat(service.getRange(yuna, LocalDate.parse("2026-11-29"), LocalDate.parse("2027-01-09"))).hasSize(1);
    }

    @Test
    void 너무_긴_기간이나_거꾸로_된_기간은_조회하지_않는다() {
        assertThatThrownBy(() -> service.getRange(yuna, LocalDate.parse("2026-01-01"), LocalDate.parse("2026-12-31")))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.getRange(yuna, LocalDate.parse("2026-12-10"), LocalDate.parse("2026-12-01")))
                .isInstanceOf(ResponseStatusException.class);
    }
}
