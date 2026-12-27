package com.gymapp.memberships;

import com.gymapp.auth.UserStatus;
import com.gymapp.people.StudentResponse;
import com.gymapp.people.StudentService;
import com.gymapp.shared.api.PageResponse;
import com.gymapp.shared.audit.AuditAction;
import com.gymapp.shared.audit.AuditService;
import com.gymapp.shared.error.ConflictException;
import com.gymapp.shared.error.InvalidDataException;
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
import java.util.UUID;

@Service
public class MembershipService {

    private static final Logger log = LoggerFactory.getLogger(MembershipService.class);
    private final MembershipRepository membershipRepository;
    private final PlanRepository planRepository;
    private final StudentService studentService;
    private final Clock clock;
    private final AuditService auditService;

    public MembershipService(MembershipRepository membershipRepository, PlanRepository planRepository, StudentService studentService, Clock clock, AuditService auditService) {
        this.membershipRepository = membershipRepository;
        this.planRepository = planRepository;
        this.studentService = studentService;
        this.clock = clock;
        this.auditService = auditService;
    }

    @Transactional
    public MembershipResponse enroll(CreateMembershipRequest request){
        StudentResponse student = studentService.find(request.studentId());
        if(student.status() == UserStatus.INACTIVE) throw new ConflictException("Aluno inativo", "STUDENT_INACTIVE");
        Plan plan = planRepository.findById(request.planId()).orElseThrow(() -> new NotFoundException("Plano nao encontrado", "PLAN_NOT_FOUND"));
        if(membershipRepository.existsByStudentIdAndStatus(student.id(), MembershipStatus.ACTIVE)) throw alreadyEnrolled();
        Membership membership = Membership.start(student.id(), plan, request.startsOn(), LocalDate.now(clock));
        try {
            membershipRepository.saveAndFlush(membership);
        }catch (DataIntegrityViolationException ex){
            throw alreadyEnrolled();
        }
        return MembershipResponse.from(membership);
    }

    @Transactional(readOnly = true)
    public PageResponse<MembershipResponse> history(UUID studentId, Pageable pageable){
        studentService.find(studentId);
        Page<Membership> membershipResponsePage = membershipRepository.findHistory(studentId, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
        return PageResponse.from(membershipResponsePage.map(MembershipResponse::from));
    }

    @Transactional
    public void cancel(UUID id, String reason, UUID actor){
        Membership membership = membershipRepository.findById(id).orElseThrow(() -> new NotFoundException("A matricula não foi encontrado", "MEMBERSHIP_NOT_FOUND"));
        cancel(membership, reason, actor);
    }


    @Transactional
    public void cancelActiveOf(UUID studentId, String reason, UUID actor){
        membershipRepository.findByStudentIdAndStatus(studentId, MembershipStatus.ACTIVE)
                .ifPresent(membership -> cancel(membership, reason, actor));
    }

    private ConflictException alreadyEnrolled(){
        return new ConflictException("Aluno já possui uma matricula ativa", "ALREADY_ENROLLED");
    }

    private void cancel(Membership membership, String reason, UUID actor){
        membership.cancel(LocalDate.now(clock));
        auditService.record(actor, AuditAction.MEMBERSHIP_CANCELLED, membership.getId(), reason);
    }
}
