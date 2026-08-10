# Logged in User Identity

This guide explains how to access the currently authenticated user's information within the application. A dedicated utility class is provided to simplify this process, which is essential for auditing, logging, and applying user-specific business logic.

-----

## The `UserAuditing` Utility

The `<base-package>.config.audit.UserAuditing` class provides static methods to reliably fetch the current user's details from the application's security context. This eliminates the need to manually interact with the security framework in your services.

### \#\# `UserAuditing.getCurrentUser()`

This method retrieves the full `User` object for the currently logged-in user.

  - **Returns**: A `User` object.
  - **Key Behavior**: This method is designed to be null-safe. If no user is found in the current security context (e.g., for system-initiated jobs or anonymous endpoints), it automatically returns a constant, **`NokodeApiConstants.SYSTEM_USER`**. This prevents `NullPointerExceptions` and ensures every action can be attributed to a principal, even the system itself.

```java
public static User getCurrentUser()
```

-----

### \#\# `UserAuditing.getCurrentUserId()`

This is a convenience method that returns only the auth id of the current user which usually corresponds to the email id.

  - **Returns**: The user's authentication ID as a `String`.
  - **Implementation**: It internally calls `getCurrentUser()` and then extracts the `authId` from the resulting `User` object.

```java
public static String getCurrentUserId()
```

-----

### \#\# `UserAuditing.isCurrentUserSystemUser()`
This is a convenience method that returns true or false based on if the current user is a System User or not.

```java
  public static boolean isCurrentUserSystemUser()
```

-----


## How to Use

You can call these static methods directly from any part of your code, such as a service class, to get the identity of the user performing an action.

#### **Example: Setting Audit Fields in a Service**

Imagine you are creating a new `Product`. You can use `UserAuditing` to automatically populate the `createdBy` field.

```java
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    public ProductDto createProduct(ProductCreateDto createDto) {
        // Convert DTO to domain entity
        Product product = productMapper.toDomain(createDto);

        // Get the current user's ID and set it as the creator
        String currentUserId = UserAuditing.getCurrentUserId();
        product.setCreatedBy(currentUserId);
        
        // Save the new product
        Product savedProduct = productRepository.save(product);

        return productMapper.toDto(savedProduct);
    }
}
```