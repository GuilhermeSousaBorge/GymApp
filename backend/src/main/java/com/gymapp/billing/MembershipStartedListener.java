package com.gymapp.billing;

import com.gymapp.memberships.MembershipCancelled;
import com.gymapp.memberships.MembershipStarted;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class MembershipStartedListener {

    private final ChargeService chargeService;

    public MembershipStartedListener(ChargeService chargeService) {
        this.chargeService = chargeService;
    }

    @EventListener
    public void on(MembershipStarted event){
        chargeService.createFirstBilling(event);
    }

    @EventListener
    public void on(MembershipCancelled event){
        chargeService.cancelUpcoming(event);
    }
}
