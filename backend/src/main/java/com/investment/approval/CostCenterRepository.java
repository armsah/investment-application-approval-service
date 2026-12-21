package com.investment.approval;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface CostCenterRepository extends JpaRepository<CostCenter, Long> {

    List<CostCenter> findByCategoryIdOrderByName(Long categoryId);
}