package com.zjgsu.scy.activity.model;
import jakarta.persistence.*;
@Entity @Table(name="reservations",uniqueConstraints=@UniqueConstraint(name="uk_activity_request",columnNames={"activity_id","request_key"}))
public class Reservation {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false) @JoinColumn(name="activity_id",nullable=false) private Activity activity;
    @Column(name="request_key",nullable=false,length=80) private String requestKey;
    protected Reservation(){}
    public Reservation(Activity activity,String key){this.activity=activity;this.requestKey=key;}
    public Long getId(){return id;}
}
