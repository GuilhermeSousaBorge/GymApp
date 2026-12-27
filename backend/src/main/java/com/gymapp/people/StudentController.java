package com.gymapp.people;

import com.gymapp.auth.CurrentUser;
import com.gymapp.shared.api.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    public ResponseEntity<StudentResponse> getStudent(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id){
        return ResponseEntity.ok(studentService.get(id, CurrentUser.from(jwt)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StudentResponse> create(@Valid @RequestBody CreateStudentRequest request){
        StudentResponse response = studentService.create(request);
        return ResponseEntity.created(URI.create("/api/students/" + response.id())).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    public ResponseEntity<PageResponse<StudentSummaryResponse>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20) Pageable pageable){
        return ResponseEntity.ok(studentService.list(CurrentUser.from(jwt),q, pageable));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StudentResponse> editStudent(@PathVariable UUID id, @Valid @RequestBody UpdateStudentRequest request){
        return ResponseEntity.ok(studentService.edit(id, request));
    }

    @PutMapping("/{id}/instructor")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StudentResponse> editInstructor(@PathVariable UUID id, @RequestBody AssignInstructorRequest request){
        return ResponseEntity.ok(studentService.editInstructor(id, request.instructorId()));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateStudent(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt){
        studentService.deactivate(id, CurrentUser.from(jwt).id());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> reactivate(@PathVariable UUID id){
        studentService.reactivate(id);
        return ResponseEntity.noContent().build();
    }
}
