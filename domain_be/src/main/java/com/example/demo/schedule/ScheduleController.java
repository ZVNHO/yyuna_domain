package com.example.demo.schedule;

import com.example.demo.auth.AuthService;
import com.example.demo.common.dto.MessageResponse;
import com.example.demo.schedule.dto.ScheduleRequest;
import com.example.demo.schedule.dto.ScheduleResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

//내 일정 캘린더 (로그인한 회원 본인 일정만)
@RestController
@RequestMapping("/schedules")
@RequiredArgsConstructor
public class ScheduleController {
    private final AuthService authService;
    private final ScheduleService scheduleService;

    @GetMapping()// 기간 안의 내 일정: /schedules?from=2026-11-30&to=2027-01-10
    public List<ScheduleResponse> list(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return scheduleService.getRange(authService.getLoginMember(authorization), from, to);
    }

    @PostMapping()
    public ScheduleResponse create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody ScheduleRequest request) {
        return scheduleService.create(authService.getLoginMember(authorization), request);
    }

    @PutMapping("/{id}")
    public ScheduleResponse update(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id,
            @RequestBody ScheduleRequest request) {
        return scheduleService.update(authService.getLoginMember(authorization), id, request);
    }

    @DeleteMapping("/{id}")
    public MessageResponse delete(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id) {
        scheduleService.delete(authService.getLoginMember(authorization), id);
        return MessageResponse.createResponse("일정을 삭제했어요.");
    }
}
