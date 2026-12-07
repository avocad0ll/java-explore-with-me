package ru.practicum.ewm.main.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.main.catalog.CatalogDto.NewUser;
import ru.practicum.ewm.main.catalog.CatalogDto.User;

import java.util.List;

@RestController
@Validated
@RequestMapping("/admin/users")
public class UserAdminController {

    private final CatalogRepository catalog;

    public UserAdminController(CatalogRepository catalog) {
        this.catalog = catalog;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public User createUser(@Valid @RequestBody NewUser request) {
        return catalog.createUser(request);
    }

    @GetMapping
    public List<User> listUsers(@RequestParam(required = false) List<Long> ids,
                                @Min(0) @RequestParam(defaultValue = "0") int from,
                                @Positive @RequestParam(defaultValue = "10") int size) {
        return catalog.listUsers(ids, from, size);
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable long userId) {
        catalog.deleteUser(userId);
    }
}
