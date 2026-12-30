package com.homeappliancestore.users_service.repository;

import com.homeappliancestore.users_service.model.Role;
import com.homeappliancestore.users_service.model.RoleEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IRoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleEnum name);
}
