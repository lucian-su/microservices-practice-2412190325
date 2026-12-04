package com.zjgsu.scy.registration.service;
import com.zjgsu.scy.registration.dto.RegistrationDtos.*;
import com.zjgsu.scy.registration.model.Registration;
import com.zjgsu.scy.registration.repository.RegistrationRepository;
import com.zjgsu.scy.registration.client.BusinessClients;
import com.zjgsu.scy.registration.exception.ApiException;
import com.zjgsu.scy.registration.messaging.RegistrationCreated;
import org.springframework.context.ApplicationEventPublisher;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
public class RegistrationService {
    private final RegistrationRepository repo; private final BusinessClients clients;
    private final ApplicationEventPublisher events;
    public RegistrationService(RegistrationRepository r,BusinessClients c,ApplicationEventPublisher events){repo=r;clients=c;this.events=events;}
    @Transactional public View create(Create c){
        if(repo.existsByMemberIdAndActivityId(c.memberId(),c.activityId())) throw new ApiException(409,"不能重复报名");
        clients.checkMember(c.memberId());
        Long reservation=clients.reserve(c.memberId(),c.activityId());
        // Remote reservation has already committed; local transaction cannot roll it back.
        Registration saved=repo.saveAndFlush(new Registration(c.memberId(),c.activityId(),reservation));
        events.publishEvent(new RegistrationCreated(UUID.randomUUID().toString(),saved.getId(),
                saved.getMemberId(),saved.getActivityId(),Instant.now().toString()));
        return View.from(saved);
    }
    public List<View> list(){return repo.findAll().stream().map(View::from).toList();}
    public View get(Long id){return View.from(repo.findById(id).orElseThrow(()->new ApiException(404,"报名不存在")));}
}
