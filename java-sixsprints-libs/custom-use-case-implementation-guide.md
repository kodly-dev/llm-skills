# Custom Use Case Implementation Guide

This document outlines the standardized approach and project structure for creating new, self-contained business logic, referred to as "use cases." Following this guide ensures consistency, maintainability, and scalability across the application.

## Project Structure

Each new use case should reside within its own package inside the `<base-package>.usecase` directory. This isolates the feature's components, making them easier to manage and understand.

The standard package structure for a new use case named `<usecasename>` is as follows:

```
<base-package>
└── usecase
    └── <usecasename>
        ├── controller
        │   └── <usecasename>Controller.java
        ├── dto
        │   ├── <usecasename>RequestDto.java
        │   └── <usecasename>ResponseDto.java
        ├── service
        │   ├── <usecasename>Service.java
        │   └── impl
        │       └── <usecasename>ServiceImpl.java
        └── mapper
            └── <usecasename>Mapper.java
```

**Note:** All components are optional and should only be created if required by the use case.

-----

## Component Guidelines

### 1\. Controller (`<usecasename>Controller`)

The controller is the entry point for the use case, exposing it as a RESTful API endpoint.

  - **Location**: `<base-package>.usecase.<usecasename>.controller`
  - **API Endpoint**: Should follow the pattern `/api/v1/<usecase-name>` (e.g., `/api/v1/user-profile`).
  - **Documentation**: All public methods must be annotated with Swagger/OpenAPI (`@Operation`, `@Tag`,  @Parameter etc.) to ensure clear API documentation. **DO NOT** use `@ApiResponse` annotations as the Kodly system automatically generates the Front end SDK from the controller return types and `@ApiResponse` might cause a hindrance for the same.
  - **Security**: Methods must be secured using the `@AppAuth` annotation.

#### **Example: `UserProfileController`**

```java
package <base-packge>.usecase.userprofile.controller;

import <base-packge>.config.annotations.AppAuth;
import <base-packge>.user.enums.ModuleEnum;
import <base-packge>.user.enums.PermissionEnum;
import <base-packge>.usecase.userprofile.dto.UpdateProfileRequestDto;
import <base-packge>.usecase.userprofile.dto.UserProfileResponseDto;
import <base-packge>.usecase.userprofile.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.sixsprints.core.utils.RestResponse;
import com.sixsprints.core.utils.RestUtil;

@RestController
@RequestMapping("/api/v1/user-profile")
@RequiredArgsConstructor
@Tag(name = "User Profile Use Cases")
public class UserProfileController {

    private final UserProfileService userProfileService;

    @PutMapping("/{userSlug}")
    @AppAuth(module = ModuleEnum.USER, permission = PermissionEnum.UPDATE)
    @Operation(summary = "some summary", description = "some description")
    public ResponseEntity<RestResponse<UserProfileResponseDto>> updateProfile(
            @Parameter(description = "Unique slug identifier of the user", required = true)
            @PathVariable String userSlug,
            @Parameter(description = "Request body containing the new user data", required = true)
            @RequestBody UpdateProfileRequestDto request) {
        
        UserProfileResponseDto response = userProfileService.update(userSlug, request);
        return RestUtil.successResponse(response);
    }
}
```

-----

### 2\. DTOs (Request/Response)

Data Transfer Objects (DTOs) define the data structure for API requests and responses. They are used to decouple the API contract from the internal domain models.

  - **Location**: `<base-package>.usecase.<usecasename>.dto`
  - **Usage**: Create specific request and response DTOs as needed. Existing DTOs can be reused if they fit the use case.
  - **Validation**: Apply `jakarta.validation` annotations (`@NotNull`, `@Size`, etc.) to request DTOs for input validation.

#### **Example: `UpdateProfileRequestDto`**

```java
package <base-packge>.usecase.userprofile.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequestDto {

    @Size(max = 50)
    private String nickName;

    @Size(max = 200)
    private String shortMessage;
}
```

-----

### 3\. Service Interface (`<usecasename>Service`)

The service interface defines the business contract for the use case. It decouples the controller from the implementation details.

  - **Location**: `<base-package>.usecase.<usecasename>.service`
  - **Documentation**: The interface and each of its methods **must** have clear Javadocs explaining their purpose, parameters, and return values.

#### **Example: `UserProfileService`**

```java
package <base-packge>.usecase.userprofile.service;

import <base-packge>.usecase.userprofile.dto.UpdateProfileRequestDto;
import <base-packge>.usecase.userprofile.dto.UserProfileResponseDto;

/**
 * Service to handle user profile-related operations.
 */
public interface UserProfileService {

    /**
     * Updates the profile information for a given user.
     *
     * @param userSlug The unique slug of the user to update.
     * @param request  The DTO containing the new profile data.
     * @return A DTO with the updated user profile information.
     */
    UserProfileResponseDto update(String userSlug, UpdateProfileRequestDto request);
}
```

-----

### 4\. Service Implementation (`<usecasename>ServiceImpl`)

This class contains the core business logic for the use case. It implements the service interface.

  - **Location**: `<base-package>.usecase.<usecasename>.service.impl`
  - **Mapping Logic**: All logic for mapping between DTOs and domain entities should be orchestrated here. The `ServiceImpl` will use an injected Mapper to perform the actual conversions.

> **Note on Error Messages**: All custom error messages intended for the end-user **must be internationalized (i18n)**. Instead of hardcoding text, add a key to the `messages.properties` files (for all supported languages) and use that key in the exception.

#### **Example: `UserProfileServiceImpl`**

```java
package <base-packge>.usecase.userprofile.service.impl;

import <base-packge>.user.domain.User;
import <base-packge>.user.service.UserCrudService;
import <base-packge>.usecase.userprofile.dto.UpdateProfileRequestDto;
import <base-packge>.usecase.userprofile.dto.UserProfileResponseDto;
import <base-packge>.usecase.userprofile.mapper.UserProfileMapper;
import <base-packge>.usecase.userprofile.service.UserProfileService;
import com.sixsprints.core.exception.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private final UserCrudService userCrudService;
    private final UserProfileMapper mapper;

    @Override
    public UserProfileResponseDto update(String userSlug, UpdateProfileRequestDto request) 
            throws EntityNotFoundException {
        // 1. Find the domain entity using an i18n key for the error
        User user = userCrudService.findBySlug(userSlug)
                .orElseThrow(() -> EntityNotFoundException.childBuilder().error("user.not.found.by.slug").build());

        // 2. Map the request DTO to the domain entity
        mapper.updateUserFromDto(request, user);
        
        // 3. Save the updated entity
        User updatedUser = userCrudService.save(user);

        // 4. Map the saved entity to the response DTO and return
        return mapper.toUserProfileResponseDto(updatedUser);
    }
}
```

#### **Example: `messages.properties`**

```properties
# src/main/resources/messages.properties

user.not.found.by.slug=User with the given slug does not exist.
```

-----

### 5\. Mapper (`<usecasename>Mapper`)

Mappers are used to automate the conversion between DTOs and domain entities. We prefer using **MapStruct** for this purpose.

  - **Location**: `<base-package>.usecase.<usecasename>.mapper`
  - **Usage**: Define an interface that declares the mapping methods. MapStruct will automatically generate the implementation.

#### **Example: `UserProfileMapper`**

```java
package <base-packge>.usecase.userprofile.mapper;

import <base-packge>.user.domain.User;
import <base-packge>.usecase.userprofile.dto.UpdateProfileRequestDto;
import <base-packge>.usecase.userprofile.dto.UserProfileResponseDto;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
    componentModel = "spring",
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface UserProfileMapper {

    // Maps the User entity to the response DTO
    UserProfileResponseDto toUserProfileResponseDto(User user);

    // Updates an existing User entity from a request DTO
    void updateUserFromDto(UpdateProfileRequestDto dto, @MappingTarget User user);

}
```

-----

### 6\. Authentication & Authorization (`<base-package>.config.annotations.AppAuth`)

Security is enforced at the controller level using the `@AppAuth` annotation.

  - **`module`** (default: ANY): Specifies the functional area, defined in `ModuleEnum`.
  - **`permission`** (default: ANY): Specifies the required action, defined in `PermissionEnum`.
  - **`required`** (default: true): Specifies if the authentication is required or not (optional). If false, it will help the request interceptor to parse the user if the auth headers are present or silently return null otherwise. No exception or error is thrown if required is false.

eg: @AppAuth(module = ModuleEnum.USER, permission = PermissionEnum.READ, required = false)

If a suitable `ModuleEnum` or `PermissionEnum` value does not exist, you must add it to the respective enum files.

#### **Example: Adding a new Permission**

```java
// In file: <base-packge>.user.enums.PermissionEnum.java

public enum PermissionEnum {
    CREATE,
    READ,
    UPDATE,
    DELETE,
    EXPORT,
    IMPORT,
    MANAGEPROFILE; // New permission added for the use case
}
```