package com.zjgsu.scy.member.dto;
import jakarta.validation.constraints.*;
import com.zjgsu.scy.member.model.Member;
public final class MemberDtos {
    public record Create(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{1,30}") String memberNo,@NotBlank @Size(max=50) String name) {}
    public record View(Long id,String memberNo,String name,boolean active) {
        public static View from(Member m){return new View(m.getId(),m.getMemberNo(),m.getName(),m.isActive());}
    }
}
