package com.zjgsu.scy.course.repository;

import com.zjgsu.scy.course.model.Course;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, String> {

  Optional<Course> findByCode(String code);
}
