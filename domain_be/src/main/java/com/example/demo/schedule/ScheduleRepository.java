package com.example.demo.schedule;

import com.example.demo.schedule.entity.Schedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

// 회원별 일정
@Mapper
public interface ScheduleRepository {

    // 기간(from~to)에 하루라도 걸치는 내 일정
    List<Schedule> findByMemberAndRange(@Param("memberId") long memberId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    Schedule findById(long id);

    int insertSchedule(Schedule schedule);

    int updateSchedule(Schedule schedule);

    int deleteById(long id);
}
