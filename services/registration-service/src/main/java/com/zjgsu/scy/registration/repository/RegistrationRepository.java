package com.zjgsu.scy.registration.repository;
import com.zjgsu.scy.registration.model.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
public interface RegistrationRepository extends JpaRepository<Registration,Long>{boolean existsByMemberIdAndActivityId(Long memberId,Long activityId);}
