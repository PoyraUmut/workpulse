package com.workpulse.branch.controller;

import com.workpulse.branch.dto.request.CreateBranchRequest;
import com.workpulse.branch.dto.request.UpdateBranchRequest;
import com.workpulse.branch.dto.response.BranchResponse;
import com.workpulse.branch.service.BranchService;
import com.workpulse.common.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/branches")
@RequiredArgsConstructor
@Tag(name = "Branch", description = "Branch management endpoints")
public class BranchController {

    private final BranchService branchService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a branch")
    public BranchResponse create(@Valid @RequestBody CreateBranchRequest request) {
        return branchService.create(request);
    }

    @GetMapping
    @Operation(summary = "List organization branches")
    public PageResponse<BranchResponse> findAll(Pageable pageable) {
        return PageResponse.from(branchService.findAll(pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a branch")
    public BranchResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateBranchRequest request) {
        return branchService.update(id, request);
    }

    @PatchMapping("/{id}/activate")
    @Operation(summary = "Reactivate a branch")
    public BranchResponse activate(@PathVariable UUID id) {
        return branchService.activate(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Deactivate a branch")
    public void deactivate(@PathVariable UUID id) {
        branchService.deactivate(id);
    }
}
