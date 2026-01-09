-- Example data for the Grade Management System

INSERT INTO Student (username, student_id, first_name, last_name)
VALUES
  ('tg123', '001234567', 'Tanmai', 'Ghosh'),
  ('jsmith', '001111111', 'John', 'Smith'),
  ('adoe', '001222222', 'Alice', 'Doe');

INSERT INTO ClassSection (course_number, term, section_number, description, year, instructor_name)
VALUES
  ('CS510', 'Fa25', 1, 'Databases (Grad)', 2025, 'Prof. X'),
  ('CS410', 'Fa25', 1, 'Databases (Undergrad)', 2025, 'Prof. X');

-- Assuming AUTO_INCREMENT assigns class_id = 1 for CS510 and 2 for CS410

INSERT INTO Category (class_id, name, weight)
VALUES
  (1, 'Homework', 30),
  (1, 'Exam', 50),
  (1, 'Project', 20);

INSERT INTO Assignment (class_id, category_id, name, description, points)
VALUES
  (1, 1, 'HW1', 'Intro homework', 10),
  (1, 1, 'HW2', 'SQL homework', 10),
  (1, 2, 'Midterm', 'Midterm exam', 100),
  (1, 3, 'Project', 'Final project', 100);

INSERT INTO Enrollment (class_id, student_pk)
VALUES
  (1, 1),
  (1, 2),
  (1, 3);

INSERT INTO Grade (assignment_id, student_pk, points)
VALUES
  (1, 1, 10),
  (2, 1, 8),
  (3, 1, 85),
  (4, 1, 95),
  (1, 2, 7),
  (2, 2, 9),
  (3, 2, 70),
  (1, 3, 9);
