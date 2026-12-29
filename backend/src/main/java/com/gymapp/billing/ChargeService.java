package com.gymapp.billing;

import com.gymapp.memberships.ActiveMembership;
import com.gymapp.memberships.MembershipCancelled;
import com.gymapp.memberships.MembershipStarted;
import com.gymapp.shared.api.PageResponse;
import com.gymapp.shared.audit.AuditAction;
import com.gymapp.shared.audit.AuditService;
import com.gymapp.shared.error.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ChargeService {

    private final ChargeRepository chargeRepository;
    private final Clock clock;
    private final AuditService auditService;

    public ChargeService(ChargeRepository chargeRepository, Clock clock, AuditService auditService) {
        this.chargeRepository = chargeRepository;
        this.clock = clock;
        this.auditService = auditService;
    }

    @Transactional
    public void createFirstBilling(MembershipStarted started){
       Charge charge = Charge.issue(started.membershipId(), started.price(), new BillingSchedule(started.startsOn(), started.period()).dueDate(0));
       chargeRepository.save(charge);
    }

    @Transactional
    public void cancelUpcoming(MembershipCancelled cancelled){
        chargeRepository.findByMembershipIdAndStatusAndDueDateAfter(cancelled.membershipId(), ChargeStatus.PENDING, cancelled.cancelledDate())
                .forEach(Charge::cancel);
    }

    /** Cria as mensalidades que faltam, com vencimento até limit (inclusive). */
    @Transactional
    public void generateUntil(ActiveMembership membership, LocalDate limit){
        Set<LocalDate> existing = chargeRepository.findDueDate(membership.membershipId());
        List<LocalDate> dueDatesUntilLimit = new BillingSchedule(membership.startsOn(), membership.periodMonths()).dueDatesUntil(limit);
        dueDatesUntilLimit.stream()
                .filter(dueDate -> !existing.contains(dueDate))
                .forEach(dueDate -> chargeRepository.save(Charge.issue(membership.membershipId(), membership.price(), dueDate)));
    }

    /** Marca como atrasada toda pendente que venceu antes de today. Devolve quantas mudaram. */
    @Transactional
    public int markOverdue(LocalDate today){
        return chargeRepository.markOverdue(today);
    }

    /** status, month e q são filtros opcionais: nulo quer dizer "sem filtro". month é o mês do vencimento. */
    @Transactional(readOnly = true)
    public PageResponse<ChargeSummaryResponse> list(ChargeStatus status, YearMonth month, String q, Pageable pageable){
        LocalDate from = month == null ? null : month.atDay(1);
        LocalDate to = month == null ? null : month.atEndOfMonth();
        Page<ChargeSummaryResponse> list = chargeRepository.search(status, from, to, q == null ? "" : q, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
        return PageResponse.from(list);
    }

    /** month nulo quer dizer o mês de hoje. */
    @Transactional(readOnly = true)
    public BillingSummaryResponse summary(YearMonth month){
        YearMonth reference = month == null ? YearMonth.now(clock) : month;
        LocalDate from = reference.atDay(1);
        LocalDate to = reference.atEndOfMonth();
        return new BillingSummaryResponse(reference.toString(), chargeRepository.sumReceived(from, to), chargeRepository.sumPending(from, to), chargeRepository.sumOverdue());
    }

    /** As mensalidades de quem está logado. userId é o id do usuário (do token), e não o do aluno. */
    @Transactional(readOnly = true)
    public PageResponse<ChargeResponse> listOfUser(UUID userId, Pageable pageable){
        Page<Charge> charges = chargeRepository.findByUserId(userId, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
        return PageResponse.from(charges.map(ChargeResponse::from));
    }

    @Transactional
    public void pay(UUID id, PayChargeRequest request, UUID actorId){
        Charge charge = find(id);
        charge.pay(request.method(), request.paidOn(), LocalDate.now(clock));
        String reason = request.method() + " em " + charge.getPaidOn();
        auditService.record(actorId, AuditAction.CHARGE_PAID, charge.getId(), reason);
    }

    @Transactional
    public void cancel(UUID id, ChargeReasonRequest request, UUID actorId){
        Charge charge = find(id);
        charge.cancel();
        auditService.record(actorId, AuditAction.CHARGE_CANCELLED, charge.getId(), request.reason());
    }

    @Transactional
    public void reopen(UUID id, ChargeReasonRequest request, UUID actorId){
        Charge charge = find(id);
        charge.reopen(LocalDate.now(clock));
        auditService.record(actorId, AuditAction.CHARGE_REOPENED, charge.getId(), request.reason());
    }

    private Charge find(UUID id){
        return chargeRepository.findById(id).orElseThrow(() -> new NotFoundException("Mensalidade não encontrada", "CHARGE_NOT_FOUND"));
    }
}
