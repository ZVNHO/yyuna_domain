package com.example.demo.schedule;

import com.example.demo.account.entity.Member;
import com.example.demo.schedule.dto.ScheduleRequest;
import com.example.demo.schedule.dto.ScheduleResponse;
import com.example.demo.schedule.entity.Schedule;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

// 회원별 일정(캘린더): 본인 일정만 보고, 등록하고, 고치고, 지울 수 있다
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScheduleService {

    static final Set<String> COLORS = Set.of("primary", "error", "success", "info", "warning", "neutral");
    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_MEMO_LENGTH = 500;
    private static final long MAX_RANGE_DAYS = 62;  // 한 번에 조회할 수 있는 기간 (달력 한 화면 = 최대 42일)
    private static final long MAX_SCHEDULE_DAYS = 366; // 일정 하나의 최대 길이

    private final ScheduleRepository scheduleRepository;

    public List<ScheduleResponse> getRange(Member loginMember, LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "조회 기간이 올바르지 않아요.");
        }
        return scheduleRepository.findByMemberAndRange(loginMember.getId(), from, to).stream()
                .map(ScheduleResponse::responseSchedule)
                .toList();
    }

    @Transactional
    public ScheduleResponse create(Member loginMember, ScheduleRequest request) {
        Schedule schedule = new Schedule();
        schedule.setMemberId(loginMember.getId());
        apply(schedule, request);
        scheduleRepository.insertSchedule(schedule);
        return ScheduleResponse.responseSchedule(schedule);
    }

    @Transactional
    public ScheduleResponse update(Member loginMember, long id, ScheduleRequest request) {
        Schedule schedule = findMine(loginMember, id);
        apply(schedule, request);
        scheduleRepository.updateSchedule(schedule);
        return ScheduleResponse.responseSchedule(schedule);
    }

    @Transactional
    public void delete(Member loginMember, long id) {
        findMine(loginMember, id);
        scheduleRepository.deleteById(id);
    }

    // 다른 회원의 일정은 있는지조차 알려주지 않도록 똑같이 404
    private Schedule findMine(Member loginMember, long id) {
        Schedule schedule = scheduleRepository.findById(id);
        if (schedule == null || schedule.getMemberId() != loginMember.getId()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "일정이 없어요.");
        }
        return schedule;
    }

    // 요청 값을 검사하고 일정에 옮겨 담는다
    private void apply(Schedule schedule, ScheduleRequest request) {
        String title = request.getTitle() == null ? "" : request.getTitle().trim();
        if (title.isEmpty() || title.length() > MAX_TITLE_LENGTH) {
            throw badRequest("제목은 1~100자로 입력해주세요.");
        }
        String memo = StringUtils.hasText(request.getMemo()) ? request.getMemo().trim() : null;
        if (memo != null && memo.length() > MAX_MEMO_LENGTH) {
            throw badRequest("메모는 500자까지 쓸 수 있어요.");
        }
        if (request.getStartDate() == null) {
            throw badRequest("날짜를 선택해주세요.");
        }
        LocalDate endDate = request.getEndDate() == null ? request.getStartDate() : request.getEndDate();
        if (endDate.isBefore(request.getStartDate())) {
            throw badRequest("종료일이 시작일보다 빨라요.");
        }
        if (ChronoUnit.DAYS.between(request.getStartDate(), endDate) > MAX_SCHEDULE_DAYS) {
            throw badRequest("일정은 1년까지 등록할 수 있어요.");
        }
        // 시간은 둘 다 있거나(시간 일정) 둘 다 없어야(종일 일정) 한다
        if ((request.getStartTime() == null) != (request.getEndTime() == null)) {
            throw badRequest("시작 시간과 종료 시간을 모두 입력하거나 종일로 선택해주세요.");
        }
        if (request.getStartTime() != null && endDate.equals(request.getStartDate())
                && request.getEndTime().isBefore(request.getStartTime())) {
            throw badRequest("종료 시간이 시작 시간보다 빨라요.");
        }
        // Set.of는 null을 넣어 물으면 예외가 나서 먼저 null을 걸러낸다
        String color = request.getColor() != null && COLORS.contains(request.getColor()) ? request.getColor() : "primary";

        schedule.setTitle(title);
        schedule.setMemo(memo);
        schedule.setStartDate(request.getStartDate());
        schedule.setEndDate(endDate);
        schedule.setStartTime(request.getStartTime());
        schedule.setEndTime(request.getEndTime());
        schedule.setColor(color);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
