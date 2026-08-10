# Scheduled Tasks Guide

This document provides the standard procedure for creating scheduled tasks (cron jobs). To ensure tasks run reliably and only once across multiple instances in a load-balanced environment, we use the **ShedLock** library.

### Prerequisites

All required libraries (Spring Scheduler, ShedLock) and configurations, including the database table for lock management, are already set up in the project. You only need to implement the scheduler logic as described below.

-----

## Project Structure

All scheduler classes **must** be placed in a dedicated package to keep them organized and separate from other business logic.

  - **Location**: `<base-package>.scheduler.<schedulername>`

-----

## How to Create a Scheduler

Creating a scheduled task involves annotating a method with `@Scheduled` and adding a `@SchedulerLock` to prevent concurrent execution.

### **Example: `CleanUpTask`**

Here is an example of a task that runs every day at 1:00 AM to clean up expired tokens.

```java
package <base-package>.scheduler.cleanup;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class CleanUpTask {

    /**
     * This task runs daily at 1:00 AM.
     * The @SchedulerLock ensures that even with multiple application instances,
     * this job will only be executed by one instance at a time.
     */
    @Scheduled(cron = "0 0 1 * * ?")
    @SchedulerLock(
        name = "dailyExpiredTokenCleanup", 
        lockAtLeastFor = "5m", 
        lockAtMostFor = "15m"
    )
    public void runCleanup() {
        log.info("Executing scheduled cleanup of expired tokens...");
        
        // --- Add business logic here ---
        
        log.info("Cleanup task finished.");
    }
}
```

### Key Annotations

1.  **`@Scheduled`** (`org.springframework.scheduling.annotation.Scheduled`)
    This is the standard Spring annotation to define *when* the task should run. You can use `cron` expressions, `fixedRate`, or `fixedDelay`.

2.  **`@SchedulerLock`** (`net.javacrumbs.shedlock.spring.annotation.SchedulerLock`)
    This is the crucial annotation from the ShedLock library that ensures the task is executed by only one instance at a time in a distributed environment.

      * **`name`**: A **unique name** for the lock across the entire application. This name is stored in the database to manage the lock.
      * **`lockAtLeastFor`**: The minimum duration the lock will be held. This prevents another instance from starting the task immediately after the first one finishes. Use a simple time format (e.g., `"30s"` for 30 seconds, `"5m"` for 5 minutes).
      * **`lockAtMostFor`**: The maximum duration the lock will be held. This is a safety measure to release the lock automatically if the executing node crashes. This value should be longer than the task is expected to run (e.g., `"15m"`).