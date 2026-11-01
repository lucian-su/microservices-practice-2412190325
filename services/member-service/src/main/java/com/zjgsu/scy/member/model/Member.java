package com.zjgsu.scy.member.model;
import jakarta.persistence.*;
@Entity @Table(name="members",uniqueConstraints=@UniqueConstraint(name="uk_member_no",columnNames="member_no"))
public class Member {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="member_no",nullable=false,length=30) private String memberNo;
    @Column(nullable=false,length=50) private String name;
    @Column(nullable=false) private boolean active=true;
    protected Member() {}
    public Member(String memberNo,String name) { this.memberNo=memberNo;this.name=name; }
    public Long getId(){return id;}
    public String getMemberNo(){return memberNo;}
    public String getName(){return name;}
    public boolean isActive(){return active;}
}
