package com.workpulse.document.repository;

import com.workpulse.document.entity.Document;
import com.workpulse.document.enums.DocumentCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    @EntityGraph(attributePaths = {"employee", "employee.manager"})
    Optional<Document> findByIdAndOrganizationId(
            UUID id,
            UUID organizationId
    );

    @EntityGraph(attributePaths = "employee")
    Page<Document> findAllByOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "employee")
    @Query("""
            select d
            from Document d
            where d.organization.id = :organizationId
              and (
                  d.employee.id = :managerId
                  or (
                      d.employee.manager.id = :managerId
                      and d.category not in :restrictedCategories
                  )
              )
            """)
    Page<Document> findAllForManager(
            @Param("managerId") UUID managerId,
            @Param("organizationId") UUID organizationId,
            @Param("restrictedCategories") Collection<DocumentCategory> restrictedCategories,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "employee")
    Page<Document> findAllByEmployeeIdAndOrganizationId(
            UUID employeeId,
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "employee")
    Page<Document> findAllByEmployee_Manager_IdAndOrganization_IdAndCategoryNotIn(
            UUID managerId,
            UUID organizationId,
            Collection<DocumentCategory> categories,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "employee")
    Page<Document> findAllByEmployeeIdAndEmployee_Manager_IdAndOrganization_IdAndCategoryNotIn(
            UUID employeeId,
            UUID managerId,
            UUID organizationId,
            Collection<DocumentCategory> categories,
            Pageable pageable
    );

}