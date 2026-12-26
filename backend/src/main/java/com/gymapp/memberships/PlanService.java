package com.gymapp.memberships;

import com.gymapp.shared.api.PageResponse;
import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.UUID;

@Service
public class PlanService {

    private final PlanRepository planRepository;

    public PlanService(PlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    @Transactional
    public PlanResponse create(PlanRequest request){
        Money price = new Money(request.priceCents());
        Plan newPlan = Plan.create(request.name(), price, request.periodMonths());
        planRepository.save(newPlan);
        return PlanResponse.from(newPlan);
    }

    @Transactional
    public PlanResponse get(UUID id){
        return PlanResponse.from(find(id));
    }

    @Transactional
    public PlanResponse edit(UUID id, PlanRequest request){
        Plan plan = find(id);
        plan.update(request.name(), new Money(request.priceCents()), request.periodMonths());
        return PlanResponse.from(plan);
    }

    @Transactional
    public void activate(UUID id){
        Plan plan = find(id);
        plan.activate();
    }

    @Transactional
    public void deactivate(UUID id){
        Plan plan = find(id);
        plan.deactivate();
    }

    @Transactional(readOnly = true)
    public PageResponse<PlanResponse> list(Boolean active, Pageable pageable){
        Page<Plan> plans;
        Pageable byName = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("name"));
        if(active == null){
            plans = planRepository.findAll(byName);
            return PageResponse.from(plans.map(PlanResponse::from));
        }
        plans = planRepository.findByActive(active, byName);
        return PageResponse.from(plans.map(PlanResponse::from));
    }

    private Plan find(UUID id){
        return planRepository.findById(id).orElseThrow(() -> new NotFoundException("Plano não encontrado", "PLAN_NOT_FOUND"));
    }
}
