package com.example.demo.schedule.dto;

import com.example.demo.schedule.entity.Schedule;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
public class ScheduleResponse {
    private long id;
    private String title;
    private String memo;
    private LocalDate startDate;
    private LocalDate endDate;
    @JsonFormat(pattern = "HH:mm")
    private LocalTime startTime;
    @JsonFormat(pattern = "HH:mm")
    private LocalTime endTime;
    private String color;

    public static ScheduleResponse responseSchedule(Schedule entity) {
        ScheduleResponse response = new ScheduleResponse();
        response.id = entity.getId();
        response.title = entity.getTitle();
        response.memo = entity.getMemo();
        response.startDate = entity.getStartDate();
        response.endDate = entity.getEndDate();
        response.startTime = entity.getStartTime();
        response.endTime = entity.getEndTime();
        response.color = entity.getColor();
        return response;
    }
}
