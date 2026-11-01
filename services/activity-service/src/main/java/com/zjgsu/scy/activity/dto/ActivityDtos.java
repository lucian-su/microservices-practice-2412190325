package com.zjgsu.scy.activity.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import com.zjgsu.scy.activity.model.Activity;
public final class ActivityDtos {
    public record Create(@NotBlank @Size(max=100) String name,@NotBlank @Size(max=120) String location,@NotNull @Future LocalDateTime startsAt,@Min(1) @Max(200) int capacity){}
    public record Reserve(@NotBlank @Size(max=80) String requestKey){}
    public record ReservationView(Long reservationId,Long activityId){}
    public record View(Long id,String name,String location,LocalDateTime startsAt,int capacity,int reserved){
        public static View from(Activity a){return new View(a.getId(),a.getName(),a.getLocation(),a.getStartsAt(),a.getCapacity(),a.getReserved());}
    }
}
