package com.gymapp.memberships;

import com.gymapp.people.StudentDeactivated;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class StudentDeactivatedListener {

    private final MembershipService membershipService;

    public StudentDeactivatedListener(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @EventListener
    public void on(StudentDeactivated event){
        membershipService.cancelActiveOf(event.studentId(), "Aluno desativado", event.actorId());
    }
}
