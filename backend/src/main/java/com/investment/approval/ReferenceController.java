package com.investment.approval;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.investment.approval.ApiModels.Reference;

@RestController
@RequestMapping("/api/reference")
@Transactional(readOnly = true)
public class ReferenceController {

    private final CategoryRepository categories;
    private final CostCenterRepository centers;

    public ReferenceController(
            CategoryRepository categories,
            CostCenterRepository centers) {

        this.categories = categories;
        this.centers = centers;
    }

    @GetMapping("/categories")
    public List<Reference> categories() {

        return categories.findAll(Sort.by("name"))
            .stream()
            .map(c -> new Reference(c.getId(), c.getName()))
            .toList();
    }

    @GetMapping("/cost-centers")
    public List<Reference> costCenters(
            @RequestParam Long categoryId) {

        return centers.findByCategoryIdOrderByName(categoryId)
            .stream()
            .map(c -> new Reference(c.getId(), c.getName()))
            .toList();
    }
}