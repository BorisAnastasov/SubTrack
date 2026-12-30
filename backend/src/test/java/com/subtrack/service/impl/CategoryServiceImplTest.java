package com.subtrack.service.impl;

import com.subtrack.dto.request.CategoryRequest;
import com.subtrack.dto.response.CategoryOptionResponse;
import com.subtrack.entity.Category;
import com.subtrack.entity.Subscription;
import com.subtrack.entity.User;
import com.subtrack.exception.category.CategoryNotFoundException;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.repository.CategoryRepository;
import com.subtrack.repository.SubscriptionRepository;
import com.subtrack.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    void testGetCategoriesSucceeds() {
        User user = createUser(42L);
        Category userCategory = createCategory(1L, "Personal", "#123", user);
        Category systemCategory = createCategory(2L, "General", "#456", null);
        when(categoryRepository.findByUserIdOrUserIsNull(42L))
                .thenReturn(List.of(userCategory, systemCategory));

        List<CategoryOptionResponse> categories = categoryService.getCategories(42L);

        assertEquals(List.of(
                new CategoryOptionResponse(1L, "Personal", "#123", true),
                new CategoryOptionResponse(2L, "General", "#456", false)), categories);
        verify(categoryRepository).findByUserIdOrUserIsNull(42L);
    }

    @Test
    void testCreateCategorySucceeds() {
        User user = createUser(42L);
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category category = invocation.getArgument(0);
            category.setId(5L);
            return category;
        });

        CategoryOptionResponse response = categoryService.createCategory(
                42L, new CategoryRequest("  Personal  ", "#abc"));

        assertEquals(new CategoryOptionResponse(5L, "Personal", "#abc", true), response);
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void testCreateCategoryUserNotFoundThrows() {
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> categoryService.createCategory(
                42L, new CategoryRequest("Personal", "#abc")));
    }

    @Test
    void testUpdateCategorySucceeds() {
        User user = createUser(42L);
        Category category = createCategory(5L, "Old name", "#123", user);
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(categoryRepository.save(category)).thenReturn(category);

        CategoryOptionResponse response = categoryService.updateCategory(
                42L, 5L, new CategoryRequest("  Updated  ", "#abc"));

        assertEquals(new CategoryOptionResponse(5L, "Updated", "#abc", true), response);
        assertEquals("Updated", category.getName());
        assertEquals("#abc", category.getColor());
        verify(categoryRepository).save(category);
    }

    @Test
    void testUpdateCategoryNotFoundThrows() {
        when(categoryRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class, () -> categoryService.updateCategory(
                42L, 5L, new CategoryRequest("Updated", "#abc")));
    }

    @Test
    void testUpdateCategoryNotOwnedByUserThrows() {
        Category category = createCategory(5L, "Personal", "#123", createUser(9L));
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));

        assertThrows(CategoryNotFoundException.class, () -> categoryService.updateCategory(
                42L, 5L, new CategoryRequest("Updated", "#abc")));
    }

    @Test
    void testUpdateSystemCategoryThrows() {
        Category category = createCategory(5L, "General", "#123", null);
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));

        assertThrows(CategoryNotFoundException.class, () -> categoryService.updateCategory(
                42L, 5L, new CategoryRequest("Updated", "#abc")));
    }

    @Test
    void testDeleteCategorySucceeds() {
        User user = createUser(42L);
        Category category = createCategory(5L, "Personal", "#123", user);
        Category anotherCategory = createCategory(6L, "Other", "#456", user);
        Subscription matchingSubscription = new Subscription();
        matchingSubscription.setCategory(category);
        Subscription otherSubscription = new Subscription();
        otherSubscription.setCategory(anotherCategory);
        Subscription uncategorizedSubscription = new Subscription();
        List<Subscription> subscriptions = List.of(
                matchingSubscription, otherSubscription, uncategorizedSubscription);
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(subscriptionRepository.findByUserId(42L)).thenReturn(subscriptions);

        categoryService.deleteCategory(42L, 5L);

        assertNull(matchingSubscription.getCategory());
        assertEquals(anotherCategory, otherSubscription.getCategory());
        assertNull(uncategorizedSubscription.getCategory());
        verify(subscriptionRepository).saveAll(subscriptions);
        verify(categoryRepository).delete(category);
    }

    @Test
    void testDeleteCategoryNotFoundThrows() {
        when(categoryRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class, () -> categoryService.deleteCategory(42L, 5L));
    }

    @Test
    void testDeleteCategoryNotOwnedByUserThrows() {
        Category category = createCategory(5L, "Personal", "#123", createUser(9L));
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));

        assertThrows(CategoryNotFoundException.class, () -> categoryService.deleteCategory(42L, 5L));
    }

    @Test
    void testDeleteSystemCategoryThrows() {
        Category category = createCategory(5L, "General", "#123", null);
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));

        assertThrows(CategoryNotFoundException.class, () -> categoryService.deleteCategory(42L, 5L));
    }

    private User createUser(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }

    private Category createCategory(Long id, String name, String color, User user) {
        return new Category(id, name, color, user);
    }
}
