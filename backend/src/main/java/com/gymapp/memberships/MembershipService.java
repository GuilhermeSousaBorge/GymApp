package com.gymapp.memberships;

import com.gymapp.auth.UserStatus;
import com.gymapp.people.StudentResponse;
import com.gymapp.people.StudentService;
import com.gymapp.shared.api.PageResponse;
import com.gymapp.shared.audit.AuditAction;
import com.gymapp.shared.audit.AuditService;
import com.gymapp.shared.error.ConflictException;
import com.gymapp.shared.error.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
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

    private final MembershipRepository membershipRepository;
    private final PlanRepository planRepository;
    private final StudentService studentService;
    private final Clock clock;
    private final AuditService auditService;
    private final ApplicationEventPublisher sender;

    public MembershipService(MembershipRepository membershipRepository, PlanRepository planRepository, StudentService studentService, Clock clock, AuditService auditService, ApplicationEventPublisher sender) {
        this.membershipRepository = membershipRepository;
        this.planRepository = planRepository;
        this.studentService = studentService;
        this.clock = clock;
        this.auditService = auditService;
        this.sender = sender;
    }

    @Transactional
    public MembershipResponse enroll(CreateMembershipRequest request){
        StudentResponse student = studentService.find(request.studentId());
        if(student.status() == UserStatus.INACTIVE) throw new ConflictException("Aluno inativo", "STUDENT_INACTIVE");
        Plan plan = planRepository.findById(request.planId()).orElseThrow(() -> new NotFoundException("Plano não encontrado", "PLAN_NOT_FOUND"));
        if(membershipRepository.existsByStudentIdAndStatus(student.id(), MembershipStatus.ACTIVE)) throw alreadyEnrolled();
        Membership membership = Membership.start(student.id(), plan, request.startsOn(), LocalDate.now(clock));
        try {
            membershipRepository.saveAndFlush(membership);
        }catch (DataIntegrityViolationException ex){
            throw alreadyEnrolled();
        }
        sender.publishEvent(new MembershipStarted(membership.getId(), membership.getPrice(), membership.getPeriodMonths(), membership.getStartsOn()));
        return MembershipResponse.from(membership);
    }

    @Transactional(readOnly = true)
    public PageResponse<MembershipResponse> history(UUID studentId, Pageable pageable){
        studentService.find(studentId);
        Page<Membership> membershipResponsePage = membershipRepository.findHistory(studentId, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
        return PageResponse.from(membershipResponsePage.map(MembershipResponse::from));
    }

    /** status e q são filtros opcionais: nulo quer dizer "sem filtro". */
    @Transactional(readOnly = true)
    public PageResponse<MembershipSummaryResponse> list(MembershipStatus status, String q, Pageable pageable){
        return PageResponse.from(membershipRepository.search(status, q == null ? "" : q, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize())));
    }

    /** A matrícula ativa de quem está logado. userId é o id do usuário (do token), e não o do aluno. */
    @Transactional(readOnly = true)
    public MembershipResponse activeOfUser(UUID userId){
        return membershipRepository.findActiveByUserId(userId)
                .map(MembershipResponse::from)
                .orElseThrow(() -> new NotFoundException("Você não tem uma matrícula ativa", "MEMBERSHIP_NOT_FOUND"));
    }

    /** Todas de uma vez, sem paginar: é uma academia só, e o job diário precisa de todas. */
    @Transactional(readOnly = true)
    public List<ActiveMembership> listActive(){
        return membershipRepository.findAllByStatus(MembershipStatus.ACTIVE).stream().map(ActiveMembership::from).toList();
    }

    @Transactional
    public void cancel(UUID id, String reason, UUID actor){
        Membership membership = membershipRepository.findById(id).orElseThrow(() -> new NotFoundException("A matrícula não foi encontrada", "MEMBERSHIP_NOT_FOUND"));
        cancel(membership, reason, actor);

    }

    @Transactional
    public void cancelActiveOf(UUID studentId, String reason, UUID actor){
        membershipRepository.findByStudentIdAndStatus(studentId, MembershipStatus.ACTIVE)
                .ifPresent(membership -> cancel(membership, reason, actor));
    }

    private ConflictException alreadyEnrolled(){
        return new ConflictException("Aluno já possui uma matrícula ativa", "ALREADY_ENROLLED");
    }

    private void cancel(Membership membership, String reason, UUID actor){
        membership.cancel(LocalDate.now(clock));
        auditService.record(actor, AuditAction.MEMBERSHIP_CANCELLED, membership.getId(), reason);
        sender.publishEvent(new MembershipCancelled(membership.getId(), LocalDate.now(clock)));
    }
}
