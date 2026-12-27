package com.gymapp.memberships;

import com.gymapp.auth.UserStatus;
import com.gymapp.people.StudentResponse;
import com.gymapp.people.StudentService;
import com.gymapp.shared.api.PageResponse;
import com.gymapp.shared.error.ConflictException;
import com.gymapp.shared.error.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class MembershipService {

    private static final Logger log = LoggerFactory.getLogger(MembershipService.class);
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

    @Transactional
    public MembershipResponse enroll(CreateMembershipRequest request){
        StudentResponse student = studentService.find(request.studentId());
        if(student.status() == UserStatus.INACTIVE) throw new ConflictException("Aluno inativo", "STUDENT_INACTIVE");
        Plan plan = planRepository.findById(request.planId()).orElseThrow(() -> new NotFoundException("Plano nao encontrado", "PLAN_NOT_FOUND"));
        if(membershipRepository.existsByStudentIdAndStatus(student.id(), MembershipStatus.ACTIVE)) throw new ConflictException("Aluno já esta matriculado nesse plano", "ALREADY_ENROLLED");
        Membership membership = Membership.start(student.id(), plan, request.startsOn(), LocalDate.now(clock));
        try {
            membershipRepository.saveAndFlush(membership);
        }catch (DataIntegrityViolationException ex){
            throw new ConflictException("Aluno já esta matriculado nesse plano", "ALREADY_ENROLLED");
        }
        return MembershipResponse.from(membership);
    }

    @Transactional(readOnly = true)
    public PageResponse<MembershipResponse> history(UUID studentId, Pageable pageable){
        studentService.find(studentId);
        Page<Membership> membershipResponsePage = membershipRepository.findHistory(studentId, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
        return PageResponse.from(membershipResponsePage.map(MembershipResponse::from));
    }
}
