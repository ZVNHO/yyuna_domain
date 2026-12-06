package com.example.demo.schedule.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class Schedule {
    private long id;
    private long memberId;
    private String title;
    private String memo;
    private LocalDate startDate;
    private LocalDate endDate;   // 하루 일정이면 startDate와 같다
    private LocalTime startTime; // null이면 종일 일정
    private LocalTime endTime;
    private String color;
}
