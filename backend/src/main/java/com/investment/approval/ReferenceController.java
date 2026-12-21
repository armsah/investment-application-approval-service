package com.investment.approval;

import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static com.investment.approval.ApiModels.*;

@RestController
@RequestMapping("/api/categories")
class ReferenceController {
    private final CategoryRepository categories;
    private final CostCenterRepository centers;
    ReferenceController(CategoryRepository categories, CostCenterRepository centers) {
        this.categories = categories; this.centers = centers;
    }

    @GetMapping List<Reference> categories() {
        return categories.findAll(Sort.by("name")).stream().map(c -> new Reference(c.id, c.name)).toList();
    }

    @GetMapping("/{id}/cost-centers")
    List<Reference> centers(@PathVariable long id) {
        if (!categories.existsById(id)) throw ApiErrors.notFound();
        return centers.findByCategoryIdOrderByName(id).stream().map(c -> new Reference(c.id, c.name)).toList();
    }
}
