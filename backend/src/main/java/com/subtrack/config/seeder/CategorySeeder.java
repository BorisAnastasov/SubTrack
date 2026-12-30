package com.subtrack.config.seeder;

import com.subtrack.entity.Category;
import com.subtrack.entity.User;
import com.subtrack.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class CategorySeeder {

    private static final List<CategoryData> DEFAULT_CATEGORIES = List.of(
            new CategoryData("Streaming", "#E50914"),
            new CategoryData("Software & Tools", "#007ACC"),
            new CategoryData("Utilities", "#F5A623"),
            new CategoryData("Entertainment", "#8E44AD"),
            new CategoryData("Productivity", "#2E86C1"),
            new CategoryData("Taxes & State", "#4A90E2"),
            new CategoryData("Health & Fitness", "#27AE60"),
            new CategoryData("Gaming", "#6C5CE7"),
            new CategoryData("News & Media", "#34495E"),
            new CategoryData("Mobile & Internet", "#16A085"),
            new CategoryData("Shopping", "#E67E22"));

    private final CategoryRepository categoryRepository;

    public Map<String, Map<String, Category>> seed(List<User> users) {
        Map<String, Category> defaults = new HashMap<>();
        for (CategoryData category : DEFAULT_CATEGORIES) {
            defaults.put(category.name(), seedCategory(category.name(), category.color(), null));
        }

        Map<String, Map<String, Category>> categoriesByUser = new HashMap<>();
        for (User user : users) {
            Map<String, Category> userCategories = new HashMap<>(defaults);
            userCategories.put("Learning", seedCategory("Learning", "#27AE60", user));
            categoriesByUser.put(user.getEmail(), userCategories);
        }
        return categoriesByUser;
    }

    private Category seedCategory(String name, String color, User user) {
        List<Category> existingCategories = categoryRepository.findByUserIdOrUserIsNull(
                user == null ? null : user.getId());
        return existingCategories.stream()
                .filter(category -> category.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> {
                    log.info("Seeding category: {}", name);
                    return categoryRepository.save(new Category(null, name, color, user));
                });
    }

    private record CategoryData(String name, String color) {
    }
}
