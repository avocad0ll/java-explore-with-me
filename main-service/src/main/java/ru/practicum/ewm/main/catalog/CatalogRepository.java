package ru.practicum.ewm.main.catalog;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.ewm.main.catalog.CatalogDto.Category;
import ru.practicum.ewm.main.catalog.CatalogDto.NewUser;
import ru.practicum.ewm.main.catalog.CatalogDto.User;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Repository
public class CatalogRepository {

    private static final RowMapper<User> USER_MAPPER =
            (row, rowNum) -> new User(row.getLong("id"), row.getString("email"), row.getString("name"));
    private static final RowMapper<Category> CATEGORY_MAPPER =
            (row, rowNum) -> new Category(row.getLong("id"), row.getString("name"));

    private final NamedParameterJdbcTemplate jdbc;

    public CatalogRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public User createUser(NewUser user) {
        return Objects.requireNonNull(jdbc.queryForObject(
                "INSERT INTO users (email, name) VALUES (:email, :name) RETURNING id, email, name",
                Map.of("email", user.email(), "name", user.name()), USER_MAPPER));
    }

    public List<User> listUsers(List<Long> ids, int from, int size) {
        var params = new MapSqlParameterSource().addValue("from", from).addValue("size", size);
        String sql = "SELECT id, email, name FROM users";
        if (ids != null && !ids.isEmpty()) {
            sql += " WHERE id IN (:ids)";
            params.addValue("ids", ids);
        }
        return jdbc.query(sql + " ORDER BY id LIMIT :size OFFSET :from", params, USER_MAPPER);
    }

    public void requireUser(long id) {
        boolean exists = Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM users WHERE id = :id)", Map.of("id", id), Boolean.class));
        if (!exists) {
            throw userNotFound(id);
        }
    }

    public void deleteUser(long id) {
        if (jdbc.update("DELETE FROM users WHERE id = :id", Map.of("id", id)) == 0) {
            throw userNotFound(id);
        }
    }

    public Category createCategory(String name) {
        return Objects.requireNonNull(jdbc.queryForObject(
                "INSERT INTO categories (name) VALUES (:name) RETURNING id, name",
                Map.of("name", name), CATEGORY_MAPPER));
    }

    public Category updateCategory(long id, String name) {
        return jdbc.query("UPDATE categories SET name = :name WHERE id = :id RETURNING id, name",
                        Map.of("id", id, "name", name), CATEGORY_MAPPER)
                .stream().findFirst().orElseThrow(() -> categoryNotFound(id));
    }

    public Category getCategory(long id) {
        return jdbc.query("SELECT id, name FROM categories WHERE id = :id", Map.of("id", id), CATEGORY_MAPPER)
                .stream().findFirst().orElseThrow(() -> categoryNotFound(id));
    }

    public List<Category> listCategories(int from, int size) {
        return jdbc.query("SELECT id, name FROM categories ORDER BY id LIMIT :size OFFSET :from",
                Map.of("from", from, "size", size), CATEGORY_MAPPER);
    }

    public void deleteCategory(long id) {
        if (jdbc.update("DELETE FROM categories WHERE id = :id", Map.of("id", id)) == 0) {
            throw categoryNotFound(id);
        }
    }

    private ResponseStatusException userNotFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "User " + id + " was not found");
    }

    private ResponseStatusException categoryNotFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Category " + id + " was not found");
    }
}
