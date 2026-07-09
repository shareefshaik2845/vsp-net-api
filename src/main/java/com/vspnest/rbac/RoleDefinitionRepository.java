package com.vspnest.rbac;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoleDefinitionRepository extends JpaRepository<RoleDefinition, String> {

    List<RoleDefinition> findAllBySuperAdminId(Long superAdminId);
}
