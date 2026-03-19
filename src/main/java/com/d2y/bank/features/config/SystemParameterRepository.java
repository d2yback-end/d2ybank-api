package com.d2y.bank.features.config;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SystemParameterRepository extends JpaRepository<SystemParameter, UUID> {

    Optional<SystemParameter> findByParamKeyAndActiveTrue(String paramKey);

    List<SystemParameter> findByParamGroupAndActiveTrue(String paramGroup);

    @Query("SELECT sp FROM SystemParameter sp WHERE sp.paramKey LIKE :prefix% AND sp.active = true")
    List<SystemParameter> findByParamKeyPrefix(@Param("prefix") String prefix);

    boolean existsByParamKey(String paramKey);

    List<SystemParameter> findAllByActiveTrue();
}
