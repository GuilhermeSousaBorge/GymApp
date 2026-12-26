package com.gymapp.memberships;

import com.gymapp.shared.api.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/plans")
@PreAuthorize("hasRole('ADMIN')")
public class PlanController {

    private final PlanService planService;


    public PlanController(PlanService planService) {
        this.planService = planService;
    }

    @PostMapping
    public ResponseEntity<PlanResponse> create(@Valid @RequestBody PlanRequest request){
        PlanResponse response = planService.create(request);
        return ResponseEntity.created(URI.create("/api/plans/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlanResponse> get(@PathVariable UUID id){
        return ResponseEntity.ok(planService.get(id));
    }

    @GetMapping
    public ResponseEntity<PageResponse<PlanResponse>> list(@RequestParam(required = false) Boolean active, @PageableDefault(size = 20) Pageable pageable){
        return ResponseEntity.ok(planService.list(active, pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PlanResponse> edit(@PathVariable UUID id, @Valid @RequestBody PlanRequest request){
        return ResponseEntity.ok(planService.edit(id, request));
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id){
        planService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<Void> activate(@PathVariable UUID id){
        planService.activate(id);
        return ResponseEntity.noContent().build();
    }
}
