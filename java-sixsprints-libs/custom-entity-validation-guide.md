# Custom Entity Validation Guide

## Overview

Custom validators allow you to implement complex validation logic that may involve database lookups, business rules, and cross-entity validation. They extend the core validation framework to provide entity-specific validation.

> **Note**: For simple field validations (required fields, length constraints, format validation), use Jakarta Bean Validation annotations (`@NotNull`, `@NotBlank`, `@Size`, `@Email`, etc.) directly on your entity fields. Custom validator classes should be used for complex business logic, database lookups, and cross-entity validations that cannot be expressed with standard annotations.

## Implementation Structure

### 1. Package Location

Validators should be placed in the appropriate package structure:

```
<base-package>/<entity-module>/validator/
```

**Example:**

- For User entity: `<base-package>/user/validator/`
- For Product entity: `<base-package>/product/validator/`
- For Order entity: `<base-package>/order/validator/`

### 2. Naming Convention

Validators should follow this naming pattern:

```
<EntityName><ValidationType>Validator
```

**Examples:**

- `UserRoleValidator` - validates user role assignments
- `ProductInventoryValidator` - validates product inventory constraints
- `OrderStatusValidator` - validates order status transitions

### 3. Required Implementation

All custom validators must implement the `EntityValidator<T>` interface:

```java
import com.sixsprints.core.validator.EntityValidator;

@Component
@RequiredArgsConstructor
public class YourEntityValidator implements EntityValidator<YourEntity> {

    @Override
    public List<String> validate(YourEntity entity) {
        // Implement validation logic here
        return List.of(); // Return empty list if validation passes
    }

    @Override
    public boolean supports(Class<?> clazz) {
        // Return true if this validator can handle the given entity type
        return YourEntity.class.isAssignableFrom(clazz);
    }
}
```

**Full Qualified Name:** `com.sixsprints.core.validator.EntityValidator<T>`

### 4. Complete Example

Here's a complete example based on the `UserRoleValidator`:

```java
package <base-package>.user.validator;

import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import <base-package>.role.domain.Role;
import <base-package>.role.service.RoleCrudService;
import <base-package>.user.domain.User;
import com.sixsprints.core.validator.EntityValidator;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class UserRoleValidator implements EntityValidator<User> {

  private final RoleCrudService roleCrudService;

  @Override
  public List<String> validate(User user) {
    List<String> errors = new ArrayList<>();

    // Validation Rule 1: Role is required
    if (StringUtils.isBlank(user.getRoleSlug())) {
      errors.add("Role is required");
    }

    // Validation Rule 2: Role must exist in database
    if (StringUtils.isNotBlank(user.getRoleSlug())) {
      Role role = roleCrudService.findOneBySlug(user.getRoleSlug()).orElse(null);
      if (role == null) {
        errors.add("Invalid role: " + user.getRoleSlug());
      }
    }

    return errors;
  }

  @Override
  public boolean supports(Class<?> clazz) {
    return User.class.isAssignableFrom(clazz);
  }
}
```

## Key Implementation Points

### Required Methods

1. **`validate(T entity)`**: Returns a list of validation error messages

   - Return empty list if validation passes
   - Return list of error messages if validation fails

2. **`supports(Class<?> clazz)`**: Determines which entity types this validator handles
   - Return `true` if the validator can handle the given entity type
   - Use `YourEntity.class.isAssignableFrom(clazz)` for matching the complete inheritance heirarchy.

### Annotations

- **`@Component`**: Makes the validator a Spring-managed bean
- **`@RequiredArgsConstructor`**: Generates constructor for dependency injection

### Dependency Injection

Validators can inject services for database operations:

```java
private final YourEntityCrudService yourEntityCrudService;
private final AnotherService anotherService;
```

## Best Practices

1. **Single Responsibility**: Each validator should focus on one aspect of validation
2. **Clear Error Messages**: Provide descriptive error messages for users
3. **Performance**: Consider caching frequently accessed data
4. **Null Safety**: Always check for null values before validation
5. **Early Returns**: Return early if critical validations fail

This validation framework provides a flexible and extensible way to implement complex business rules and database-related validations for your entities.