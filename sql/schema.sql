-- ============================================================
-- SCHEMA: Grade Management System
-- Target: MySQL 8.0
-- ============================================================

DROP TABLE IF EXISTS Grade;
DROP TABLE IF EXISTS Enrollment;
DROP TABLE IF EXISTS Assignment;
DROP TABLE IF EXISTS Category;
DROP TABLE IF EXISTS ClassSection;
DROP TABLE IF EXISTS Student;

-- ============================================================
-- STUDENT
-- ============================================================

CREATE TABLE Student (
  student_pk INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  student_id VARCHAR(20) NOT NULL,
  first_name VARCHAR(100) NOT NULL,
  last_name VARCHAR(100) NOT NULL,
  UNIQUE KEY uk_studentid (student_id)
) ENGINE=InnoDB;

-- ============================================================
-- CLASS SECTION
-- ============================================================

CREATE TABLE ClassSection (
  class_id INT AUTO_INCREMENT PRIMARY KEY,
  course_number VARCHAR(20) NOT NULL,
  term VARCHAR(10) NOT NULL,
  section_number INT NOT NULL,
  description VARCHAR(255) NOT NULL,
  year INT,
  instructor_name VARCHAR(255),
  UNIQUE KEY uk_class (course_number, term, section_number),
  INDEX idx_class_course_term (course_number, term)
) ENGINE=InnoDB;

-- ============================================================
-- CATEGORY
-- ============================================================

CREATE TABLE Category (
  category_id INT AUTO_INCREMENT PRIMARY KEY,
  class_id INT NOT NULL,
  name VARCHAR(100) NOT NULL,
  weight DECIMAL(7,2) NOT NULL,
  UNIQUE KEY uk_category_class_name (class_id, name),
  CONSTRAINT fk_category_class
    FOREIGN KEY (class_id) REFERENCES ClassSection(class_id)
    ON DELETE CASCADE
) ENGINE=InnoDB;

-- ============================================================
-- ASSIGNMENT
-- ============================================================

CREATE TABLE Assignment (
  assignment_id INT AUTO_INCREMENT PRIMARY KEY,
  class_id INT NOT NULL,
  category_id INT NOT NULL,
  name VARCHAR(100) NOT NULL,
  description TEXT,
  points DECIMAL(7,2) NOT NULL,
  UNIQUE KEY uk_assignment_class_name (class_id, name),
  INDEX idx_assignment_class (class_id),
  INDEX idx_assignment_category (category_id),
  CONSTRAINT fk_assignment_class
    FOREIGN KEY (class_id) REFERENCES ClassSection(class_id)
    ON DELETE CASCADE,
  CONSTRAINT fk_assignment_category
    FOREIGN KEY (category_id) REFERENCES Category(category_id)
    ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ============================================================
-- ENROLLMENT
-- ============================================================

CREATE TABLE Enrollment (
  class_id INT NOT NULL,
  student_pk INT NOT NULL,
  PRIMARY KEY (class_id, student_pk),
  INDEX idx_enroll_student (student_pk),
  CONSTRAINT fk_enrollment_class
    FOREIGN KEY (class_id) REFERENCES ClassSection(class_id)
    ON DELETE CASCADE,
  CONSTRAINT fk_enrollment_student
    FOREIGN KEY (student_pk) REFERENCES Student(student_pk)
    ON DELETE CASCADE
) ENGINE=InnoDB;

-- ============================================================
-- GRADE
-- ============================================================

CREATE TABLE Grade (
  assignment_id INT NOT NULL,
  student_pk INT NOT NULL,
  points DECIMAL(7,2) NOT NULL,
  PRIMARY KEY (assignment_id, student_pk),
  INDEX idx_grade_student (student_pk),
  CONSTRAINT fk_grade_assignment
    FOREIGN KEY (assignment_id) REFERENCES Assignment(assignment_id)
    ON DELETE CASCADE,
  CONSTRAINT fk_grade_student
    FOREIGN KEY (student_pk) REFERENCES Student(student_pk)
    ON DELETE CASCADE
) ENGINE=InnoDB;
