package com.zjgsu.scy.member.service;
import com.zjgsu.scy.member.dto.MemberDtos.*;
import com.zjgsu.scy.member.model.Member;
import com.zjgsu.scy.member.repository.MemberRepository;
import com.zjgsu.scy.member.exception.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
public class MemberService {
    private final MemberRepository repo;
    public MemberService(MemberRepository repo){this.repo=repo;}
    @Transactional public View create(Create input){
        if(repo.existsByMemberNo(input.memberNo())) throw new ApiException(409,"成员编号已存在");
        return View.from(repo.saveAndFlush(new Member(input.memberNo(),input.name())));
    }
    public View get(Long id){return View.from(repo.findById(id).orElseThrow(()->new ApiException(404,"成员不存在")));}
    public List<View> list(){return repo.findAll().stream().map(View::from).toList();}
}
