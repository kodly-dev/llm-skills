# Extending Authentication with Custom Checks

The user authentication system can be extended to include custom validation logic beyond standard role checks. This is achieved by overriding a specific method in your `AuthInterceptor.java` file, which extends `AbstractRoleBasedAuthInterceptor<User, Role>`.

## Core Method to Override

The primary method for adding your custom logic is `checkCustomAttributes`. The base class provides this "hook" for you to implement.

### `checkCustomAttributes`

This method is automatically called by the interceptor after basic authentication (like role validation) has passed. You override this method to add your own business logic.

**Method Signature (from Base Class):**

```java
protected void checkCustomAttributes(T user, boolean required) throws NotAuthenticatedException {
  // This is empty by default in the abstract class.
  // You must provide your own implementation in AuthInterceptor.java.
}
```

**Parameters:**

* `T user`: The user object (in your case, `User`) that has been successfully authenticated so far.
* `boolean required`: A flag indicating if the authentication check being performed is mandatory. You **must** pass this flag to the `throwException` helper.

## Helper Method

The base class provides a convenient helper method to correctly throw a `NotAuthenticatedException` based on whether the check was required.

### `throwException`

This helper method will only throw an exception if the `required` flag is `true`. You should always use this method to report a failure in your custom check.

**Method Signature (from Base Class):**

```java
protected void throwException(boolean required, String message) throws NotAuthenticatedException {
  if (required) {
    throw NotAuthenticatedException.childBuilder().error(message).build();
  }
}
```

**Parameters:**

* `boolean required`: The same `required` flag passed into `checkCustomAttributes`.
* `String message`: The error message (or i18n key) to include in the exception if it's thrown.

## Example Implementation

Below is an example of how to implement `checkCustomAttributes` in your `AuthInterceptor.java` to verify that a user's account is active and has completed the onboarding process.

This example uses i18n (internationalization) keys as the error messages. Just make sure these keys are present in the messages.properties and the Kodly framework will automatically resolve these keys into translated messages.

**File: `AuthInterceptor.java`**

```java
package com.example.security;

// Assuming imports for your User, Role, and NotAuthenticatedException
import com.example.model.User;
import com.example.model.Role;
import com.example.exception.NotAuthenticatedException;

/**
 * This interceptor extends the base role-based auth and adds
 * custom attribute checks.
 */
public class AuthInterceptor extends AbstractRoleBasedAuthInterceptor<User, Role> {

    // ... other methods you may have overridden ...

    /**
     * This method is automatically called during the authentication process.
     * We override it to add our custom validation logic.
     */
    @Override
    protected void checkCustomAttributes(User user, boolean required) throws NotAuthenticatedException {
        
        // It's good practice to call the super method, though it may be empty.
        super.checkCustomAttributes(user, required);

        // --- 1. Custom Check: User Account is Active ---
        // We assume the User object has a method like `isActive()`.
        
        if (!user.isActive()) {
            // Use the helper method to throw an exception, passing the i18n key.
            String errorMsg = "auth.error.accountDisabled";
            throwException(required, errorMsg);
        }

        // --- 2. Custom Check: User has Completed Onboarding ---
        // We assume the User object has a flag `hasCompletedOnboarding`.

        if (!user.hasCompletedOnboarding()) {
            // If the user hasn't completed onboarding, we block access.
            String errorMsg = "auth.error.onboardingIncomplete";
            throwException(required, errorMsg);
        }

        // --- 3. Custom Check: User is not in a "locked" state ---
        if (user.isLocked()) {
             String errorMsg = "auth.error.accountLocked";
             throwException(required, errorMsg);
        }

        // If all custom checks pass, the method simply returns.
    }

    // ... other methods ...
}
```