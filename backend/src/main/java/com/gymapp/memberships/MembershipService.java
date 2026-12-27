package com.gymapp.memberships;

import com.gymapp.people.StudentService;
import com.gymapp.shared.api.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

@Service
public class MembershipService {

    private final MembershipRepository membershipRepository;
    private final PlanRepository planRepository;
    private final StudentService studentService;
    private final Clock clock;

    public MembershipService(MembershipRepository membershipRepository, PlanRepository planRepository, StudentService studentService, Clock clock) {
        this.membershipRepository = membershipRepository;
        this.planRepository = planRepository;
        this.studentService = studentService;
        this.clock = clock;
    }

    public MembershipResponse enroll(CreateMembershipRequest request){
        throw new UnsupportedOperationException("B15, passo 2: matricular");
    }

    public PageResponse<MembershipResponse> history(UUID studentId, Pageable pageable){
        throw new UnsupportedOperationException("B15, passo 3: histórico");
    }
}
