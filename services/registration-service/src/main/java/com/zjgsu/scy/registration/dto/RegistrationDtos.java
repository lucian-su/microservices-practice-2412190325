package com.zjgsu.scy.registration.dto;
import jakarta.validation.constraints.*;
import com.zjgsu.scy.registration.model.Registration;
import java.time.LocalDateTime;
public final class RegistrationDtos {
    public record Create(@NotNull @Positive Long memberId,@NotNull @Positive Long activityId){}
    public record View(Long id,Long memberId,Long activityId,Long reservationId,LocalDateTime registeredAt){
        public static View from(Registration r){return new View(r.getId(),r.getMemberId(),r.getActivityId(),r.getReservationId(),r.getRegisteredAt());}
    }
}
