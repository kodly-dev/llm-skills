# CRUD API Generation Guidelines

This document outlines the standardized approach and project structure for creating a new CRUD API for an entity, referred to as "use cases." Following this guide ensures consistency, maintainability, and scalability across the application.

## Project Structure

Each new use case should reside within its own package inside the `<base-package>.usecase` directory. This isolates the feature's components, making them easier to manage.

```
<base-package>
└── usecase
    └── <usecasename>
        ├── controller
        │   └── <usecasename>Controller.java
        └── service
            ├── <usecasename>Service.java
            └── impl
                └── <usecasename>ServiceImpl.java

```

---

## Component Guidelines

### 1. Controller (`<usecasename>Controller`)

The controller is the entry point for the use case, exposing it as a RESTful API endpoint.

* **Location**: `<base-package>.usecase.<usecasename>.controller`
* **API Endpoint**: Should follow the pattern `/api/v1/<usecase-name>` (e.g., `/api/v1/users`).
* **Documentation**: All public methods must be annotated with Swagger/OpenAPI (`@Operation`, `@Tag`). **DO NOT** use `@ApiResponse` annotations as the Kodly system automatically generates the Frontend SDK from the controller return types.
* **Security**: Methods must be secured using the `@AppAuth` annotation.

#### **Example: `UserController**`

```java
package <base-package>.usecase.user.controller;

import <base-package>.config.annotations.AppAuth;
import <base-package>.user.enums.ModuleEnum;
import <base-package>.user.enums.PermissionEnum;
import <base-package>.user.domain.???.UserCreateDto;
import <base-package>.user.domain.???.UserDetailDto;
import <base-package>.usecase.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.sixsprints.core.utils.RestResponse;
import com.sixsprints.core.utils.RestUtil;
import com.sixsprints.core.exception.EntityAlreadyExistsException;
import com.sixsprints.core.exception.EntityInvalidException;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User CRUD Use-cases")
public class UserController {

    private final UserService userService;

    @PostMapping("/")
    @AppAuth(module = ModuleEnum.USER, permission = PermissionEnum.CREATE)
    @Operation(summary = "Create a new user")
    public ResponseEntity<RestResponse<UserDetailDto>> createUser(@RequestBody @Valid UserCreateDto user) 
            throws EntityAlreadyExistsException, EntityInvalidException {
        
        UserDetailDto response = userService.create(user);
        return RestUtil.successResponse(response);
    }
}

```

---

### 2. Service Interface (`<usecasename>Service`)

The service interface defines the business contract. It decouples the controller from the implementation details.

#### **Example: `UserService**`

```java
package <base-package>.usecase.user.service;

import <base-package>.user.domain.???.UserCreateDto;
import <base-package>.user.domain.???.UserDetailDto;
import com.sixsprints.core.exception.EntityAlreadyExistsException;
import com.sixsprints.core.exception.EntityInvalidException;

/**
 * Service to handle user-related operations.
 */
public interface UserService {

    /**
     * Creates a new user in the system.
     *
     * @param userDto The DTO containing the user data.
     * @return A DTO with the created user details.
     * @throws EntityAlreadyExistsException if the user already exists.
     */
    UserDetailDto create(UserCreateDto userDto) throws EntityAlreadyExistsException, EntityInvalidException;
}

```

---

### 3. Service Implementation (`<usecasename>ServiceImpl`)

This class contains the core business logic. It orchestrates mapping between DTOs and domain entities and interacts with the core CrudService.

* **Location**: `<base-package>.usecase.<usecasename>.service.impl`
* **Mapping**: Use the specialized `DetailDtoMapper`.
* **Persistence**: Use `insertOne()` for creating new records to ensure unique constraint validation.

#### **Example: `UserServiceImpl**`

```java
package <base-package>.usecase.user.service.impl;

import <base-package>.user.domain.User;
import <base-package>.user.service.UserCrudService;
import <base-package>.user.domain.???.UserCreateDto;
import <base-package>.user.domain.???.UserDetailDto;
import <base-package>.user.domain.mapper.UserDetailDtoMapper;
import <base-package>.user.service.UserService;
import com.sixsprints.core.exception.EntityAlreadyExistsException;
import com.sixsprints.core.exception.EntityInvalidException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserCrudService userCrudService;
    private final UserDetailDtoMapper mapper;

    @Override
    public UserDetailDto create(UserCreateDto userDto) throws EntityAlreadyExistsException, EntityInvalidException {
        
        // 1. Map the request DTO to the domain entity
        User user = mapper.toEntity(userDto);
        
        // 2. Insert the entity (triggers EntityAlreadyExistsException if duplicate and EntityInvalidException if invalid)
        User savedUser = userCrudService.insertOne(user);

        // 3. Map the saved entity to the response DTO and return
        return mapper.toDto(savedUser);
    }
}

```

---

### 4. Authentication & Authorization

Security is enforced at the controller level using the `@AppAuth` annotation. Ensure the `ModuleEnum` and `PermissionEnum` are updated as needed.

```java
@AppAuth(module = ModuleEnum.USER, permission = PermissionEnum.CREATE)

```

---

### 5. Error Messages (i18n)

All custom error messages for the end-user must be internationalized. Use the `messages.properties` file for key mapping.

```properties
# src/main/resources/messages.properties
user.already.exists=A user with this unique identifier already exists.

```

** Note if generating the tasks for this, create a single task with all the details for the API so that it can be generated and tested in one go.