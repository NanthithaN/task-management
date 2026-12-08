# Task Management System

A RESTful Task Management System built using **Java, Spring Boot, Spring Data JPA, and PostgreSQL**. The application allows users to be managed and tasks to be created, assigned, updated, searched, and tracked based on their status and priority.

The project follows a layered architecture to separate API handling, business logic, and data persistence. It also includes input validation, centralized exception handling, password hashing configuration, and soft deletion to preserve historical task records.

---

## 1. Technologies Used

| Technology      | Purpose                         |
| --------------- | ------------------------------- |
| Java            | Backend programming language    |
| Spring Boot     | Application development         |
| Spring Web      | Building REST APIs              |
| Spring Data JPA | Database interaction            |
| Hibernate       | ORM implementation              |
| PostgreSQL      | Relational database             |
| Maven           | Dependency management and build |
| Bean Validation | Request validation              |
| BCrypt          | Password hashing                |
| Postman         | API testing                     |
| Git and GitHub  | Version control                 |

---

## 2. Project Features

### User Management

- Create a new user.
- Retrieve all users.
- Retrieve a user using their ID.
- Search users using their email address.
- Update user details.
- Deactivate users using soft deletion.
- Prevent deactivation when the user has not started or in-progress assigned tasks.
- Prevent inactive users from receiving new task assignments.

### Task Management

- Create new tasks.
- Retrieve all tasks.
- Retrieve a task using its ID.
- Update existing tasks.
- Partially update tasks using the PATCH method.
- Delete tasks.
- Assign tasks to users.
- Track who assigned each task.
- Search tasks using multiple filters.

### Task Search and Filtering

Tasks can be searched using the following optional filters:

- Task status: NOT_STARTED, IN_PROGRESS, COMPLETED.
- Task priority: HIGH, MEDIUM, LOW.
- Assigned user ID.

Multiple filters can be combined in a single request.

### User Deletion (Soft Deletion and Permanent Deletion)

The application supports both soft deletion and permanent deletion to preserve task history and maintain referential integrity.

**Soft Deletion**

When a user is deactivated:

- Their `active` field is changed to `false`.
- Their database record remains available.
- Existing task relationships are preserved.
- Historical completed tasks remain associated with the original user.
- They cannot receive new task assignments.

A user cannot be deactivated if they have tasks assigned to them with `NOT_STARTED` or `IN_PROGRESS` status. Those tasks must first be completed or reassigned.

**Permanent Deletion**

Permanent deletion physically removes a user record from the database. To prevent broken foreign-key relationships and preserve task history, the application enforces the following conditions:

- The user must already be inactive (`active = false`).
- The user must not be referenced by any task as either the assignee (`assignedTo`) or the assigner (`assignedBy`).
- If any task references the user, permanent deletion is rejected with a business-rule error.
- Only when these conditions are satisfied is the user record physically deleted.

This two-step deletion approach preserves historical task information while allowing permanent removal only when it is safe to do so.

---

## 3. Project Architecture

The application follows a layered architecture.

```text
Client (Postman)
      |
      v
Controller Layer
      |
      v
Service Layer
      |
      v
Repository Layer
      |
      v
PostgreSQL Database
```

### Controller Layer

Handles incoming HTTP requests and returns appropriate HTTP responses.

Responsibilities:

- Define REST API endpoints.
- Accept request data.
- Extract path variables and query parameters.
- Call service methods.
- Return appropriate ResponseEntity responses.

### Service Layer

Contains the application's business logic.

Responsibilities:

- Create and update users and tasks.
- Validate business rules.
- Check user availability before task assignment.
- Handle soft deletion.
- Search and filter tasks.
- Coordinate repository operations.

### Repository Layer

Handles data persistence and retrieval.

The project uses repository interfaces and separate implementations for different storage profiles.

- In-memory repository implementation using Java collections.
- PostgreSQL repository implementation using Spring Data JPA.

### Model Layer

Contains the JPA entity classes representing database tables.

- User
- Task

### DTO Layer

Data Transfer Objects separate API request and response structures from database entities.

- UserRequest
- UserResponse
- TaskRequest
- TaskResponse
- TaskPatchRequest

### Exception Layer

Contains custom exceptions and centralized exception handling.

- ResourceNotFoundException
- DuplicateResourceException
- BusinessRuleException
- GlobalExceptionHandler

### Configuration Layer

Contains application configuration classes.

- PasswordConfig: Configures BCryptPasswordEncoder as a Spring-managed PasswordEncoder bean.

---

## 4. Database Design

The application contains two primary entities: User and Task.

### User Entity

Stores user information.

| Field    | Description                                     |
| -------- | ----------------------------------------------- |
| userId   | Primary key                                     |
| userName | User's name                                     |
| email    | User's email address                            |
| password | Stored password hash when encoded before saving |
| regDate  | User registration date                          |
| active   | Indicates whether the user is active            |

### Task Entity

Stores task information.

| Field       | Description                              |
| ----------- | ---------------------------------------- |
| taskId      | Primary key                              |
| title       | Task title                               |
| description | Task description                         |
| createdAt   | Task creation timestamp                  |
| updatedAt   | Last updated timestamp                   |
| dueDate     | Task deadline                            |
| assignedTo  | User responsible for completing the task |
| assignedBy  | User who assigned the task               |
| priority    | Task priority                            |
| status      | Current task status                      |

### Entity Relationships

The relationship between User and Task is:

**One User → Many Tasks**

The Task entity contains two Many-to-One relationships with User:

1. `assignedTo`: Identifies the user responsible for completing the task.
2. `assignedBy`: Identifies the user who assigned the task.

Both foreign keys reference `users.user_id`.

The relationship preserves task assignment information even after a user is deactivated.

---

## 5. REST API Endpoints

Base URLs:

- Users: `/api/users`
- Tasks: `/api/tasks`

### User APIs

| HTTP Method | Endpoint                          | Description                 |
| ----------- | --------------------------------- | --------------------------- |
| POST        | `/api/users`                      | Create a user               |
| GET         | `/api/users`                      | Retrieve all users          |
| GET         | `/api/users/{id}`                 | Retrieve user by ID         |
| GET         | `/api/users/search?email={email}` | Search user by email        |
| PUT         | `/api/users/{id}`                 | Update user                 |
| DELETE      | `/api/users/{id}`                 | Soft delete/deactivate user |

### Task APIs

| HTTP Method | Endpoint                          | Description                               |
| ----------- | --------------------------------- | ----------------------------------------- |
| POST        | `/api/tasks`                      | Create a task                             |
| GET         | `/api/tasks`                      | Retrieve all tasks                        |
| GET         | `/api/tasks/{id}`                 | Retrieve task by ID                       |
| PUT         | `/api/tasks/{id}`                 | Update complete task details              |
| PATCH       | `/api/tasks/{id}`                 | Partially update task details             |
| DELETE      | `/api/tasks/{id}`                 | Delete a task                             |
| GET         | `/api/tasks/status/{status}`      | Retrieve tasks by status                  |
| GET         | `/api/tasks/priority/{priority}`  | Retrieve tasks by priority                |
| GET         | `/api/tasks/assigned-to/{userId}` | Retrieve tasks assigned to a user         |
| GET         | `/api/tasks/assigned-by/{userId}` | Retrieve tasks created/assigned by a user |
| GET         | `/api/tasks/search`               | Search tasks using multiple filters       |

### Multi-Filter Search

The search endpoint supports optional query parameters.

Example:

```http
GET /api/tasks/search?status=PENDING&priority=HIGH&assignedTo=2
```

Other examples:

```http
GET /api/tasks/search?status=COMPLETED
```

```http
GET /api/tasks/search?priority=HIGH
```

```http
GET /api/tasks/search?assignedTo=2
```

```http
GET /api/tasks/search
```

When multiple filters are supplied, the results must match all the specified conditions.

---

## 6. PUT vs PATCH

The application supports both PUT and PATCH for updating tasks.

### PUT

PUT is used to update the complete task details.

Example:

```http
PUT /api/tasks/1
```

```json
{
  "title": "Complete documentation",
  "description": "Prepare project documentation",
  "dueDate": "2027-01-15T10:00:00",
  "assignedTo": 2,
  "assignedBy": 1,
  "priority": "HIGH",
  "status": "IN_PROGRESS"
}
```

### PATCH

PATCH is used to update only the fields supplied in the request.

Example:

```http
PATCH /api/tasks/1
```

```json
{
  "status": "COMPLETED"
}
```

Another example:

```json
{
  "assignedTo": 2
}
```

The service updates only the specified fields and preserves the remaining task information.

Task reassignment is allowed only to active users.

---

## 7. Business Rules

The application enforces the following business rules:

1. A task must be assigned to an existing user.
2. The user assigning a task must also exist.
3. Inactive users cannot receive new task assignments.
4. A user with not started or in-progress assigned tasks cannot be deactivated.
5. Tasks can be reassigned to another active user.
6. Completed task records remain associated with their original users unless explicitly reassigned.
7. User deactivation does not physically remove the user record.
8. Task and user operations are handled through the service layer.

---

## 8. Validation and Exception Handling

Bean Validation annotations are used to validate incoming request data.

Examples include:

- `@NotBlank` – Prevents empty or blank text fields.
- `@NotNull` – Ensures required fields are supplied.
- `@Size` – Restricts field length.
- `@Positive` – Ensures IDs or numeric values are positive.
- `@Future` – Validates future dates.
- `@Pattern` – Validates values against a specified pattern.

### Centralized Exception Handling

A GlobalExceptionHandler handles application exceptions and returns structured error responses.

| Exception                               | HTTP Status | Purpose                               |
| --------------------------------------- | ----------- | ------------------------------------- |
| ResourceNotFoundException               | 404         | Requested user or task does not exist |
| DuplicateResourceException              | 409         | Duplicate user information            |
| BusinessRuleException                   | 409         | Business rule violation               |
| MethodArgumentNotValidException         | 400         | Invalid request DTO                   |
| HttpMessageNotReadableException         | 400         | Invalid JSON or enum value            |
| MethodArgumentTypeMismatchException     | 400         | Invalid path or query parameter type  |
| Generic Exception                       | 500         | Unexpected server-side errors         |

Error responses include details such as timestamp, HTTP status, message, and request path.

---

## 9. Password Security

The application includes a PasswordConfig class that registers a Spring-managed PasswordEncoder bean using BCryptPasswordEncoder.

BCrypt is a one-way password hashing algorithm.

---

## 10. Transaction Management

The service layer uses Spring's `@Transactional` annotation for operations that involve multiple database actions.

For example:

- Creating and updating tasks.
- Updating task assignments.
- Deactivating users after checking task assignments.

Transactions help ensure that related database operations are committed together or rolled back when an operation fails.

---

## 11. Repository Implementations

The project supports two persistence profiles.

### In-Memory Profile

Uses Java collections such as ArrayList to store application data during runtime.

Implementation classes:

- InMemoryUserRepository
- InMemoryTaskRepository

This profile is useful for testing application logic without a PostgreSQL database.

### PostgreSQL Profile

Uses Spring Data JPA and Hibernate to interact with PostgreSQL.

Implementation classes:

- JpaUserRepositoryAdapter
- JpaTaskRepositoryAdapter
- SpringDataUserRepository
- SpringDataTaskRepository

The adapters implement the application's repository interfaces and delegate database operations to Spring Data JPA.

This keeps the service layer independent of the underlying storage implementation.

---

## 12. Project Structure

```text
task_management/
│
├── src/main/java/com/example/task_management/
│   │
│   ├── config/
│   │   └── PasswordConfig.java
│   │
│   ├── controller/
│   │   ├── UserController.java
│   │   └── TaskController.java
│   │
│   ├── dto/
│   │   ├── UserRequest.java
│   │   ├── UserResponse.java
│   │   ├── TaskRequest.java
│   │   ├── TaskResponse.java
│   │   └── TaskPatchRequest.java
│   │
│   ├── exception/
│   │   ├── ResourceNotFoundException.java
│   │   ├── DuplicateResourceException.java
│   │   ├── BusinessRuleException.java
│   │   ├── ApiErrorResponse.java
│   │   └── GlobalExceptionHandler.java
│   │
│   ├── model/
│   │   ├── User.java
│   │   ├── Task.java
│   │   ├── TaskStatus.java
│   │   └── TaskPriority.java
│   │
│   ├── repository/
│   │   ├── UserRepository.java
│   │   ├── TaskRepository.java
│   │   │
│   │   ├── impl/
│   │   │   ├── InMemoryUserRepository.java
│   │   │   └── InMemoryTaskRepository.java
│   │   │
│   │   └── jpa/
│   │       ├── JpaUserRepositoryAdapter.java
│   │       ├── JpaTaskRepositoryAdapter.java
│   │       ├── SpringDataUserRepository.java
│   │       └── SpringDataTaskRepository.java
│   │
│   ├── service/
│   │   ├── UserService.java
│   │   └── TaskService.java
│   │
│   └── TaskManagementApplication.java
│
└── src/main/resources/
    ├── application.properties
    ├── application-memory.properties
    └── application-postgres.properties
```

---

## 13. Running the Application

### Prerequisites

- Java Development Kit
- Maven
- PostgreSQL
- IntelliJ IDEA or another Java IDE
- Postman

### Step 1: Clone the repository

```bash
git clone <your-github-repository-url>
```

### Step 2: Open the project

Open the cloned project in IntelliJ IDEA and allow Maven to download the dependencies.

### Step 3: Create the PostgreSQL database

```sql
CREATE DATABASE task_management;
```

### Step 4: Configure database credentials

Set the following environment variables:

```text
DB_USERNAME=postgres
DB_PASSWORD=your_database_password
```

### Step 5: Select the PostgreSQL profile

Configure the active Spring profile:

```properties
spring.profiles.active=postgres
```

Alternatively, configure `postgres` as the active profile in your IDE's run configuration.

### Step 6: Run the application

Run:

```text
TaskManagementApplication.java
```

The application starts on the configured server port, which is `8080` by default in Spring Boot.

### Step 7: Test the APIs

Use Postman to test the user and task endpoints.

---

## 14. Testing Scenarios

The following scenarios can be used to verify application behavior:

| Test Case                                     | Expected Result                 |
| --------------------------------------------- | ------------------------------- |
| Create a user with valid details              | User created                    |
| Create a duplicate user email                 | 409 Conflict                    |
| Retrieve a user with an invalid ID            | 404 Not Found                   |
| Create a task with valid user IDs             | Task created                    |
| Create a task with an invalid user ID         | 404 Not Found                   |
| Update a task using PUT                       | Task updated                    |
| Update selected fields using PATCH            | Only supplied fields updated    |
| Search tasks using multiple filters           | Matching tasks returned         |
| Deactivate a user with completed tasks only   | User marked inactive            |
| Deactivate a user with pending tasks          | 409 Conflict                    |
| Deactivate a user with in-progress tasks      | 409 Conflict                    |
| Assign a task to an inactive user             | 409 Conflict                    |
| Retrieve historical tasks of an inactive user | Original task records preserved |

---

## 15. Future Improvements

Potential enhancements for future versions include:

- Implement pagination for task and user retrieval.
- Move multi-filter search from Java-side filtering to database-level dynamic queries using JPA Specifications.
- Add database indexes for frequently searched columns.
- Implement authentication and role-based authorization.
- Add task assignment history and audit logging.
- Introduce task comments and project management features.

---

## 16. Learning Outcomes

Through this project, the following concepts are practiced:

- REST API development using Spring Boot.
- Layered architecture and separation of concerns.
- Dependency Injection and Inversion of Control.
- Entity relationships using JPA and Hibernate.
- PostgreSQL database integration.
- CRUD operations.
- DTO-based request and response handling.
- Bean Validation.
- Centralized exception handling.
- Transaction management.
- Password hashing using BCrypt.
- Soft deletion and referential integrity.
- Optional multi-criteria filtering.
- Repository abstraction and multiple persistence implementations.

---

## 17. Document

It contains screenshots of postman testing.
https://docs.google.com/document/d/1nmQReahfIO_sNCW_Vt6LqlJf3t0L7fwThUAIAVwRn_0/edit?usp=sharing
