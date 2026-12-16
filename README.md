# WorkFlow360

**Employee Task and Workflow Management System**

WorkFlow360 is an Android application designed to help organizations manage employee tasks, monitor progress, and improve team communication.

## Features

- **Login:** Sign in as a Manager or Employee.
- **Task Management:** Create, assign, edit, and track tasks.
- **Task Approvals:** Employees submit completed tasks for manager approval.
- **Comments:** Communicate about individual tasks.
- **Announcements:** View company-wide announcements.
- **Notifications:** Receive task updates and deadline reminders.
- **Analytics:** Monitor task completion and employee performance.
- **Priority Assistant:** Identify tasks that need attention.
- **Offline Support:** Access locally stored information and synchronize changes when internet access returns.

## Technologies Used

- Kotlin
- Android Studio
- Jetpack Compose and Material Design 3
- MVVM Architecture
- Room Database (SQLite)
- Retrofit and OkHttp
- JSON Server REST API
- Kotlin Coroutines and Flow
- WorkManager
- JUnit and MockWebServer

## Getting Started

### 1. Open the Android application

Open the WorkFlow360 project in Android Studio, allow Gradle to synchronize, and run the application using an Android emulator or compatible Android device.

### 2. Start the backend

Open a terminal in the `Backend` folder and run:

```bash
npm install
npm start
```

The backend runs on port `3000`.

For the Android emulator, the default backend address is:

```text
http://10.0.2.2:3000/
```

The application can also operate offline using its local database and seeded demo data.

## Demo Accounts

| Role | Email | Password |
|---|---|---|
| Manager | maya.chen@workflow360.demo | Manager@123 |
| Employee | daniel.okafor@workflow360.demo | Employee@123 |
| Employee | priya.nair@workflow360.demo | Employee@123 |
| Employee | lucas.moreau@workflow360.demo | Employee@123 |

## How to Use the App

### Manager
1. Log in using the Manager account.
2. View the dashboard and task analytics.
3. Create tasks and assign them to employees.
4. Monitor employee progress.
5. Review submitted tasks and approve or reject them.
6. Publish company announcements.

### Employee
1. Log in using an Employee account.
2. View assigned tasks on the dashboard.
3. Open a task and update its progress.
4. Submit completed tasks for manager approval.
5. Read comments, announcements, and notifications.
6. Check upcoming deadlines and task priorities.

## Offline Synchronization

WorkFlow360 stores application data locally using Room. Changes made offline are queued and synchronized with the backend when a network connection becomes available.

## Notes

- The backend uses JSON Server for demonstration purposes.
- Authentication and role permissions are not production-grade security.
- A working backend connection is recommended for testing synchronization and shared data.
- Deadline reminders are scheduled using Android WorkManager and may not occur at an exact time.

---
**WorkFlow360 | Enterprise Android Application Project**
