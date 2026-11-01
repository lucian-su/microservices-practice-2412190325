package com.zjgsu.scy.activity.repository;
import com.zjgsu.scy.activity.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface ReservationRepository extends JpaRepository<Reservation,Long>{
    Optional<Reservation> findByActivityIdAndRequestKey(Long activityId,String requestKey);
}
