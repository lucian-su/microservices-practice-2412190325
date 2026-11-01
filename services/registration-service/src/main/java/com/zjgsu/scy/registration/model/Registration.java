package com.zjgsu.scy.registration.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="registrations",uniqueConstraints=@UniqueConstraint(name="uk_member_activity",columnNames={"member_id","activity_id"}))
public class Registration {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="member_id",nullable=false) private Long memberId;
    @Column(name="activity_id",nullable=false) private Long activityId;
    @Column(nullable=false) private Long reservationId;
    @Column(nullable=false) private LocalDateTime registeredAt;
    protected Registration(){}
    public Registration(Long member,Long activity,Long reservation){memberId=member;activityId=activity;reservationId=reservation;registeredAt=LocalDateTime.now().withNano(0);}
    public Long getId(){return id;} public Long getMemberId(){return memberId;} public Long getActivityId(){return activityId;}
    public Long getReservationId(){return reservationId;} public LocalDateTime getRegisteredAt(){return registeredAt;}
}
