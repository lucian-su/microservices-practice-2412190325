package com.zjgsu.scy.member.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.zjgsu.scy.member.model.Member;
public interface MemberRepository extends JpaRepository<Member,Long> { boolean existsByMemberNo(String memberNo); }
