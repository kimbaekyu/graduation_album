-- 같은 반의 동명이인 학생 레코드를 허용합니다.
-- 적용 전 DB를 백업하고 SHOW INDEX FROM student; 로 실제 인덱스 이름을 확인하세요.
-- 외래 키가 복합 유니크 인덱스를 사용 중일 수 있으므로 반 FK용 일반 인덱스를 먼저 만듭니다.
ALTER TABLE student ADD INDEX idx_student_classroom_id (classroom_id);
ALTER TABLE student DROP INDEX uk_student_classroom_name;
