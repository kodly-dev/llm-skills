# Schema Fields in Java Code Generation

This document explains how specific fields from `SchemaFieldDto` and `SchemaDto` are used in the Java code generation process.

## SchemaFieldDto Fields

### `foreignField`

**Type:** `String`
**Format:** `SchemaName::fieldName` (e.g., `User::email`, `Organisation::slug`)

**Usage:**

- Stored as metadata for documentation and AI context
- Used in schema embedding/vectorization
- Represented as `@ForeignKey('fieldName')` in schema descriptions
- **Note:** Not directly used in generated Java code; relationships handled at database/application level

---

### `defaultValueGenerationStrategy`

**Type:** `DefaultValueGenerationEnum`
**Values:** `DATABASE_ID`, `UUID`, `CUSTOM_SEQUENTIAL_ID`, `CURRENT_TIMESTAMP`, `CUSTOM_EXPRESSION`, `CURRENT_USER`, `PREDEFINED_VALUE`, `HANDLED_BY_SYSTEM`

**Usage:**

- **Field Classification:** Identifies ID fields (`DATABASE_ID`, `UUID`, `CUSTOM_SEQUENTIAL_ID`) and auto-generated fields
- **DTO Generation:** Fields with this strategy set are **excluded from Create DTOs** (auto-generated fields like IDs, timestamps, user tracking are not in request DTOs)
- Fields remain in Domain entity and Detail DTOs

**Example:** A field with `valueGenerationStrategy = DATABASE_ID` will not appear in `CreateDto` but will be in the Domain entity.

---

### `defaultValue`

**Type:** `String`  
**Used when:** `defaultValueGenerationStrategy = PREDEFINED_VALUE`

**Usage:**

- Generates `enhanceEntity()` method in Service class
- Automatically sets default values for null fields when creating/updating entities
- Handles different types: String (quoted), primitives (direct), enums/static fields (static reference like `BigDecimal.ZERO`)

**Generated Examples:**

```java
// Simple String default
@Override
protected void enhanceEntity(MyEntity entity) {
  super.enhanceEntity(entity);
  if (entity.getStatus() == null) {
    entity.setStatus("ACTIVE");
  }
}

// Complex type with static field reference (defaultValue = "ZERO")
@Override
protected void enhanceEntity(MyEntity entity) {
  super.enhanceEntity(entity);
  if (entity.getBalance() == null) {
    entity.setBalance(BigDecimal.ZERO);
  }
}
```

---

## SchemaDto Fields

### `isAuthEntity`

**Type:** `Boolean`

**Usage:**

1. **Template Selection:**

   - `true` → uses `domain.auth.yaml` (extends `AbstractAuthenticableEntity`, generates `authId()` method)
   - `false` → uses `domain.yaml`

2. **Controller Generation:**

   - Auth entities generate **Auth Controllers** (Signup, Login, Password Reset) instead of CRUD controllers

3. **Repository Generation:**

   - Generates `findByAuthField()` method (e.g., `findByEmail(String email)`)

4. **Service Generation:**
   - Adds context for auth-related DTOs (SignupDto, LoginDto, etc.)

**Generated Example:**

```java
// Domain
public class User extends AbstractAuthenticableEntity {
  @Override
  public String authId() {
    return this.email;
  }
}

// Repository
public interface UserRepository extends MongoRepository<User, String> {
  User findByEmail(String email);
}
```

---

## Common Errors and Fixes

### 1. Invalid `defaultValue` Configuration

**Error Pattern:**

```
entity.setField(xxxx) // Wrong value or compilation error
```

**Common Causes:**

- Using empty string `""` for complex types (BigDecimal, Enum, etc.) leads to `xxx.` as default value error
- Mismatch between `defaultValue` string and actual field data type
- Missing static field reference for complex types

**Examples:**

❌ **Incorrect:**

```json
{
  "name": "balance",
  "fieldDataType": {
    "dataTypeFqn": "java.math.BigDecimal"
  },
  "defaultValueGenerationStrategy": "PREDEFINED_VALUE",
  "defaultValue": "" // WRONG: Empty string for complex type
}
```

**Error:** Generates `entity.setBalance(BigDecimal.)` - compilation error

✅ **Correct:**

```json
{
  "name": "balance",
  "fieldDataType": {
    "dataTypeFqn": "java.math.BigDecimal"
  },
  "defaultValueGenerationStrategy": "PREDEFINED_VALUE",
  "defaultValue": "ZERO" // Correct: Static field reference
}
```

**Result:** Generates `entity.setBalance(BigDecimal.ZERO)`

**Fix Guidelines:**

- **String fields:** Use actual string value (e.g., `"ACTIVE"`)
- **Primitive/Boxed types:** Use literal value (e.g., `"0"`, `"1"`, `"true"`)
- **Complex types (BigDecimal, Enum, etc.):** Use static field/method name (e.g., `"ZERO"`, `"ACTIVE"`, `"emptyList()"`)
- **Never use empty string `""` for non-String types**

---

### 2. Invalid Validation FQN

**Error Pattern:**

- Compilation errors in generated domain classes
- Missing validation annotations
- Incorrect annotation parameters

**Common Causes:**

- Wrong package path (e.g., `javax.validation` instead of `jakarta.validation`)
- Incorrect annotation class name
- Missing required annotation parameters

**Examples:**

❌ **Incorrect:**

```json
{
  "validations": [
    {
      "annotationFqn": "javax.validation.constraints.NotNull" // WRONG: Old package
    }
  ]
}
```

✅ **Correct:**

```json
{
  "validations": [
    {
      "annotationFqn": "jakarta.validation.constraints.NotNull" // Correct: Jakarta package
    }
  ]
}
```

**Common Validation FQNs:**

- `jakarta.validation.constraints.NotNull`
- `jakarta.validation.constraints.Size`
- `jakarta.validation.constraints.Min`
- `jakarta.validation.constraints.Max`
- `jakarta.validation.constraints.Email`
- `jakarta.validation.constraints.Pattern`

**Fix Guidelines:**

- Always use `jakarta.validation.constraints.*` (not `javax.validation`)
- Verify annotation class names match Jakarta Validation API
- Include required parameters in `params` object (e.g., `min`, `max` for `@Size`)

---

### 3. Invalid Field Data Type FQN

**Error Pattern:**

- Wrong import statements in generated code
- Compilation errors due to missing classes
- Incorrect type references

**Common Causes:**

- Missing package prefix (e.g., `String` instead of `java.lang.String`)
- Incorrect package path
- Wrong class name or typo

**Examples:**

❌ **Incorrect:**

```json
{
  "name": "email",
  "fieldDataType": {
    "dataTypeFqn": "String" // WRONG: Missing package
  }
}
```

**Error:** May generate incorrect imports or compilation errors

✅ **Correct:**

```json
{
  "name": "email",
  "fieldDataType": {
    "dataTypeFqn": "java.lang.String" // Correct: Full FQN
  }
}
```

**Common Data Type FQNs:**

- `java.lang.String`
- `java.lang.Integer`
- `java.lang.Long`
- `java.lang.Double`
- `java.lang.Boolean`
- `java.math.BigDecimal`
- `java.time.LocalDate`
- `java.time.LocalDateTime`
- `java.util.List`
- `java.util.Map`

**Fix Guidelines:**

- Always use fully qualified names (FQN) with complete package path
- For generics, use format: `java.util.List<java.lang.String>`
- Verify FQN matches actual Java class location
- Check for typos in package or class names

---

## Summary

| Field                            | Usage                         | Impact                                                                  |
| -------------------------------- | ----------------------------- | ----------------------------------------------------------------------- |
| `foreignField`                   | Metadata/documentation        | Schema descriptions only, not in generated code                         |
| `defaultValueGenerationStrategy` | Field classification          | Excludes from Create DTOs, identifies ID/auto-generated fields          |
| `defaultValue`                   | Service enhancement           | Generates `enhanceEntity()` method to set defaults                      |
| `isAuthEntity`                   | Template/controller selection | Uses auth template, generates Auth Controller, adds `findByAuthField()` |

## Best Practices

- **foreignField:** Use format `SchemaName::fieldName`
- **defaultValueGenerationStrategy:**
  - `DATABASE_ID`/`UUID`/`CUSTOM_SEQUENTIAL_ID` for primary keys
  - `CURRENT_TIMESTAMP` for `createdAt`/`updatedAt`
  - `CURRENT_USER` for `createdBy`/`lastModifiedBy`
  - `PREDEFINED_VALUE` with `defaultValue` for static defaults
- **defaultValue:** Only set when strategy is `PREDEFINED_VALUE`, match field data type
- **isAuthEntity:** Set `true` only for auth entities; ensure at least one field has `isAuthField = true`