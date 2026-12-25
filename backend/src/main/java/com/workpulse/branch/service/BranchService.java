package com.workpulse.branch.service;

import com.workpulse.branch.dto.request.CreateBranchRequest;
import com.workpulse.branch.dto.request.UpdateBranchRequest;
import com.workpulse.branch.dto.response.BranchResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface BranchService {
    BranchResponse create(CreateBranchRequest request);
    Page<BranchResponse> findAll(Pageable pageable);
    BranchResponse update(UUID id, UpdateBranchRequest request);
    void deactivate(UUID id);
    BranchResponse activate(UUID id);
}
