# Exception Handling and Internationalization (i18n)

This document provides an overview of the custom exceptions used in this library, focusing on how to use them with error keys for internationalization and argument substitution.

-----

## `com.sixsprints.core.exception.BaseException`

This is a custom **checked exception** that serves as the base for all other checked exceptions in the library. It is designed to work with a `RestExceptionHandler` to provide localized error messages.

  * **`httpStatus`**: The HTTP status code to be returned to the client.
  * **`error`**: A key that corresponds to an entry in the message properties files (e.g., `error.entity.not.found`) or a direct error message. Using a key is the **recommended approach** to support internationalization.
  * **`args`**: A list of arguments to be dynamically inserted into the localized error message.
  * **`data`**: Any additional data to be sent with the error response.

### Note

The `BaseException` and all its children exceptions are **checked** and must be added to the thrown clause of the methods where they are being used so that the code can compile without issues.

-----

## `com.sixsprints.core.exception.BaseRuntimeException`

This is a custom **unchecked exception** that serves as the base for all other unchecked exceptions in the library. It has the same properties as `BaseException`.

-----

## Specific Exceptions

The following exceptions extend `BaseException` and provide more specific error handling for common scenarios. They are all part of the `com.sixsprints.core.exception` package.

  * **`EntityAlreadyExistsException`**: Thrown when an attempt is made to create an entity that already exists. (HTTP Status: `409 CONFLICT`)
  * **`EntityInvalidException`**: Thrown when an entity fails validation. (HTTP Status: `406 NOT_ACCEPTABLE`)
  * **`EntityNotFoundException`**: Thrown when an entity cannot be found in the database. (HTTP Status: `404 NOT_FOUND`)
  * **`NotAuthenticatedException`**: Thrown when a user is not authenticated to access a resource. (HTTP Status: `403 FORBIDDEN`)
  * **`NotAuthorizedException`**: Thrown when a user is not authorized to perform a specific action. (HTTP Status: `401 UNAUTHORIZED`)

### Notes about the exceptions

  * All these specific exceptions have a default **HTTP status** already set.
  * They provide a **`childBuilder()`** method to set a custom error key and arguments if needed.

### Exception Construction
Always use `childBuilder()` for custom exceptions to ensure proper i18n and exception chaining:
```java
// Correct
throw EntityInvalidException.childBuilder()
    .error("user.activation.self.error")
    .build();

// Avoid
throw new EntityInvalidException("Hardcoded message");

-----

## How to Use Error Keys and Arguments

Instead of hard-coding error messages, you should use error keys in the `error()` method. This allows the `RestExceptionHandler` to look up the appropriate message for the user's selected `Locale`. You can also provide arguments that will be inserted into the message.

The exceptions provide an **`arg(Object)`** builder method that can be **called multiple times** to create a `List<Object>` of arguments. These arguments will be used to format the final error message in the order they were added.

**Example:**

```java
@Service
@RequiredArgsConstructor
public class ProductService {

  public Product updateProductCategory(String productId, String newCategory) throws EntityInvalidException {
    // Some business logic...
    
    if (!isValidCategory(newCategory)) {
      throw EntityInvalidException.childBuilder()
        .error("error.product.category.invalid") // Use a key instead of a message
        .arg(newCategory)                        // First argument {0}
        .arg(productId)                          // Second argument {1}
        .build();
    }
    // ... rest of the code
  }
}
```

-----

### Internationalization (i18n) for Error Messages
All user-facing error messages must be defined in `messages.properties` and referenced using keys.

**Steps**:
1. Define the message in `src/main/resources/messages.properties`:
```properties
user.activation.self.error=Users cannot activate or deactivate their own account.
```
2. Reference the key in exceptions:
```java
throw EntityInvalidException.childBuilder().error("user.activation.self.error").build();
```
Check for the exising messages.properties files for the supported languages in the project codebase. Append new keys to the exising file so that no overwrites happen. If file is not present for a language, create it in the `src/main/resources` directory.

  * **Default (English):** `messages.properties`
  * **Spanish:** `messages_es.properties`
  * **French:** `messages_fr.properties`

The keys in these files should match the `error` key you set in the exception. Use `{0}`, `{1}`, etc., as placeholders for the arguments you provide.

**`src/main/resources/messages.properties` (English)**

```properties
error.product.category.invalid=The category '{0}' is not valid for product with ID: {1}.
error.validation.field.required=The field '{0}' is required.
```

**`src/main/resources/messages_es.properties` (Spanish)**

```properties
error.product.category.invalid=La categoría '{0}' no es válida para el producto con ID: {1}.
error.validation.field.required=El campo '{0}' es obligatorio.
```

### Automatic Resolution

A `RestExceptionHandler` is already configured in the application. It automatically intercepts thrown exceptions, identifies the user's `Locale` from the incoming request, and uses the `error` key and `args` to generate a translated and formatted error message.

-----

## Validation with Jakarta Annotations

You can also use error keys for validation messages with Jakarta Bean Validation annotations. Instead of a hard-coded message, you can provide a key enclosed in curly braces `{}`.

**Example DTO:**

```java
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProductDto {

  @NotBlank(message = "{validation.product.name.notblank}")
  @Size(min = 3, max = 50, message = "{validation.product.name.size}")
  private String name;

  @NotNull(message = "{validation.product.price.notnull}")
  private Double price;

  // Getters and Setters
}
```

You would then add the corresponding keys to your `messages.properties` files.

**`src/main/resources/messages.properties`**

```properties
validation.product.name.notblank=Product name cannot be empty.
validation.product.name.size=Product name must be between {2} and {1} characters.
validation.product.price.notnull=Product price is required.
```

When a validation constraint is violated, the framework will use these keys to generate the appropriate localized error messages. Note that for some annotations like `@Size`, the argument indices (`{1}`, `{2}`) correspond to the annotation's attributes (`max`, `min` respectively).