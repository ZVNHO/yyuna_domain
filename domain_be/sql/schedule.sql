-- 회원별 일정(캘린더). 운영 DB에서 새 버전 배포 전에 한 번 실행하세요.
CREATE TABLE IF NOT EXISTS schedule
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id  BIGINT       NOT NULL,
    title      VARCHAR(100) NOT NULL,
    memo       VARCHAR(500) NULL,
    start_date DATE         NOT NULL,
    end_date   DATE         NOT NULL,          -- 하루 일정이면 start_date와 같다
    start_time TIME         NULL,              -- 시간이 없으면 종일 일정
    end_time   TIME         NULL,
    color      VARCHAR(20)  NOT NULL DEFAULT 'primary',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NULL,
    INDEX idx_schedule_member_date (member_id, start_date, end_date),
    FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
);
