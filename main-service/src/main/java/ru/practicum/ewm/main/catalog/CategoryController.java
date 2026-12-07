package ru.practicum.ewm.main.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.main.catalog.CatalogDto.Category;
import ru.practicum.ewm.main.catalog.CatalogDto.CategoryName;

import java.util.List;

@RestController
@Validated
public class CategoryController {

    private final CatalogRepository catalog;

    public CategoryController(CatalogRepository catalog) {
        this.catalog = catalog;
    }

    @PostMapping("/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public Category createCategory(@Valid @RequestBody CategoryName request) {
        return catalog.createCategory(request.name());
    }

    @PatchMapping("/admin/categories/{catId}")
    public Category updateCategory(@PathVariable long catId, @Valid @RequestBody CategoryName request) {
        return catalog.updateCategory(catId, request.name());
    }

    @DeleteMapping("/admin/categories/{catId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable long catId) {
        catalog.deleteCategory(catId);
    }

    @GetMapping("/categories")
    public List<Category> listCategories(@Min(0) @RequestParam(defaultValue = "0") int from,
                                         @Positive @RequestParam(defaultValue = "10") int size) {
        return catalog.listCategories(from, size);
    }

    @GetMapping("/categories/{catId}")
    public Category getCategory(@PathVariable long catId) {
        return catalog.getCategory(catId);
    }
}
