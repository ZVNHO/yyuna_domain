package com.example.demo.schedule.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

// 일정 등록·수정 요청 (날짜 "2026-12-06", 시간 "14:30")
@Getter
@Setter
public class ScheduleRequest {
    private String title;
    private String memo;
    private LocalDate startDate;
    private LocalDate endDate;   // 비우면 startDate와 같은 날
    private LocalTime startTime; // 둘 다 비우면 종일 일정
    private LocalTime endTime;
    private String color;
}
