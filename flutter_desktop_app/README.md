# ETPM Suite — Flutter Desktop Application

Native desktop client built with **Flutter**, **Riverpod**, **Dio**, **GoRouter**, **Material 3** (Light & Dark themes), **`fl_chart`**, **`flutter_secure_storage`**, **`window_manager`**, and **`file_selector`**.

Communicates directly with the existing REST API backend (**Apache Grails 7** or **Scala Play**) at `http://localhost:8080` (configurable via `--dart-define=API_BASE_URL=...` or the **Server** button on the Login screen). Zero backend changes required.

## Features Implemented

- **Authentication**: Login, Remember Email, single-flight Bearer JWT refresh using the backend's `HttpOnly` `etpm_refresh_token` cookie persisted securely via OS keyring (`flutter_secure_storage`), Logout with JTI revocation, and Server URL switcher.
- **Role-Based Navigation Shell**: Persistent dark sidebar, topbar with role badge & Light/Dark toggle (`Ctrl+Shift+T`), responsive drawer on narrow windows.
- **4 Role-Specific Dashboards**:
  - Super Admin Control Panel (`fl_chart` task distribution pie chart, live PG + Valkey health status, audit activity)
  - Admin Dashboard (staffing KPIs, inline Pending Approval queue with Approve / Reject reason modal)
  - Project Manager Desk (project cards + Team Member Stats table)
  - Employee Workspace (pending work highlight, assigned projects, upcoming deadlines)
- **Projects Management**: Search, status & approval filters, paginated table, create modal (with initial members), details view, add/remove members, assign manager, approve/reject/delete confirm dialogs, and native CSV export.
- **Kanban Board**: 3 columns (`TO DO`, `DOING`, `DONE`), native drag-and-drop + quick-move buttons, **strict 1-`DOING` WIP banner (`0/1` or `1/1`)**, `409 Conflict` handling, and task history dialog.
- **Users Management**: Search, role & status filters, pagination, create modal with password policy validation, change roles dialog, deactivate & permanent delete confirm dialogs, and native CSV export.
- **Roles & Permissions**: Role cards with permission chips, create custom roles dialog, and full permissions catalog.
- **Audit Logs & System Settings**: Inline-editable settings, filterable/paginated audit logs with JSON metadata viewer dialog, and native CSV export.

## Requirements & Platform Setup

### Linux Desktop Prerequisites (Ubuntu / Debian)
```bash
sudo apt-get update && sudo apt-get install -y \
  clang cmake ninja-build pkg-config libgtk-3-dev liblzma-dev \
  libsecret-1-dev libjsoncpp-dev
```

### Run & Test Commands
```bash
cd flutter_desktop_app
flutter pub get
flutter analyze
flutter test

# Run against local Grails 7 + WAF stack
flutter run -d linux --dart-define=API_BASE_URL=http://localhost:8080

# Release builds (run on the target OS)
flutter build linux --release
flutter build windows --release
```

### Windows MSIX Packaging (run on Windows)
Add `msix` as a dev dependency on Windows and run:
```bash
flutter build windows --release
dart run msix:create
```

## API Integration Notes

- Uses all existing REST endpoints defined in `lib/core/network/api_endpoints.dart` (identical contract across `grails-backend/` and `backend/`).
- No WebView wrapper, no fake/mock production data, and no hardcoded production secrets.
- **Limitations (not present in backend API)**: file uploads/downloads, password reset emails, self-service registration, and push notifications do not exist in the backend and are therefore not simulated in the client.
