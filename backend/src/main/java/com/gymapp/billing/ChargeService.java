package com.gymapp.billing;

import com.gymapp.memberships.MembershipCancelled;
import com.gymapp.memberships.MembershipStarted;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ChargeService {

    private final ChargeRepository chargeRepository;

    public ChargeService(ChargeRepository chargeRepository) {
        this.chargeRepository = chargeRepository;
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
}
