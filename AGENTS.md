# STAMonopoly Agent Instructions

## Port 8080 Conflict Handling

STAMonopoly runs on port 8080 by default (configured via `server.port=8080` in `backend/pom.xml`).

### If port 8080 is occupied

Spring Boot will refuse to start and print an error like:
```
PORT_ALREADY_IN_USE: Port 8080 is already in use
```

**Do not automatically terminate unrelated Java processes.** Instead:

1. Find the existing STAMonopoly process:
   - PowerShell: `Get-Process java | Select-Object Id, ProcessName, CPU, PM`
   - Or: `netstat -ano | Select-String "8080"` to find the PID

2. Stop it:
   - PowerShell: `Stop-Process -Id <PID> -Force`

3. Then restart with `mvn -f backend/pom.xml spring-boot:run`

### Automatic browser launch

`mvn spring-boot:run` automatically opens `http://localhost:8080/` in the default browser once Spring Boot is ready (via `BrowserLauncher` component listening for `ApplicationReadyEvent`). Browser-launch failures are logged and swallowed; they never crash the backend.

### No Node.js build dependency

The frontend is vanilla HTML/CSS/JavaScript served directly by Spring Boot from `src/main/resources/static/`. No Node.js, npm, Vite, or frontend build step is required.
