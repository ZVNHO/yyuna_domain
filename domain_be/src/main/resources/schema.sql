CREATE TABLE IF NOT EXISTS yuna
(
    yuna  INT AUTO_INCREMENT PRIMARY KEY,
    age   INT,
    hobby VARCHAR(100),
    job   VARCHAR(50)
    );

CREATE TABLE IF NOT EXISTS member
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(50)  NOT NULL UNIQUE,
    password   VARCHAR(100) NOT NULL,
    name       VARCHAR(50)  NOT NULL,
    email      VARCHAR(100) NULL UNIQUE,
    phone      VARCHAR(20)  NULL UNIQUE,
    token      VARCHAR(100) NULL UNIQUE,
    token_expires_at DATETIME NULL, -- 로그인 만료 시각 (발급·연장 후 30분)
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS phone_verification
(
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    phone             VARCHAR(20)  NOT NULL UNIQUE,
    code_hash         VARCHAR(100) NOT NULL,
    attempts          INT          NOT NULL DEFAULT 0,
    sent_count        INT          NOT NULL DEFAULT 1,
    window_started_at DATETIME     NOT NULL,
    last_sent_at      DATETIME     NOT NULL,
    expires_at        DATETIME     NOT NULL,
    verified_token    VARCHAR(100) NULL UNIQUE,
    verified_at       DATETIME     NULL
    );

CREATE TABLE IF NOT EXISTS password_reset
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id  BIGINT       NOT NULL UNIQUE,
    code_hash  VARCHAR(100) NOT NULL,
    attempts   INT          NOT NULL DEFAULT 0,
    expires_at DATETIME     NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS login_code
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id  BIGINT       NOT NULL UNIQUE,
    challenge  VARCHAR(100) NOT NULL UNIQUE,
    code_hash  VARCHAR(100) NOT NULL,
    attempts   INT          NOT NULL DEFAULT 0,
    expires_at DATETIME     NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS guestbook
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id  BIGINT       NOT NULL,
    content    VARCHAR(500) NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NULL,
    FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS guestbook_reply
(
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    guestbook_id    BIGINT       NOT NULL,
    parent_reply_id BIGINT       NULL,
    member_id       BIGINT       NOT NULL,
    content         VARCHAR(500) NOT NULL,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NULL,
    FOREIGN KEY (guestbook_id) REFERENCES guestbook (id) ON DELETE CASCADE,
    FOREIGN KEY (parent_reply_id) REFERENCES guestbook_reply (id) ON DELETE CASCADE,
    FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS library_file
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id  BIGINT       NOT NULL,
    name       VARCHAR(255) NOT NULL,
    file_size  BIGINT       NOT NULL,
    content    MEDIUMBLOB   NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS library_reply
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    file_id    BIGINT       NOT NULL,
    member_id  BIGINT       NOT NULL,
    content    VARCHAR(500) NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (file_id) REFERENCES library_file (id) ON DELETE CASCADE,
    FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
    );

INSERT INTO yuna (yuna, age, hobby, job)
SELECT 1, 24, '베이킹', '개발자'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM yuna WHERE yuna = 1);
-- 마이페이지 이메일 변경 인증 코드 (새 이메일로 발송, 10분 유효)
CREATE TABLE IF NOT EXISTS email_change
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id  BIGINT       NOT NULL UNIQUE,
    email      VARCHAR(100) NOT NULL,
    code_hash  VARCHAR(100) NOT NULL,
    attempts   INT          NOT NULL DEFAULT 0,
    expires_at DATETIME     NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
    );

-- 회원별 일정(캘린더). 본인 일정만 보고 고칠 수 있다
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
