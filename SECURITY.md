# Security and Local Configuration

Never commit API keys, database credentials, email app passwords, private user notes, logs, or generated build output. Local `db.properties` and `secrets.properties` files are ignored by Git and may be used for development; keep real values only in those local files or environment variables.

The application supports these environment variables:

- `TAKEANOTE_DB_URL`, `TAKEANOTE_DB_USER`, `TAKEANOTE_DB_PASSWORD` for database access.
- `TAKEANOTE_EMAIL_USERNAME`, `TAKEANOTE_EMAIL_PASSWORD` for sending email.
- `GEMINI_API_KEY` for AI features; `GEMINI_MODEL` is optional.

`.env.example` is a reference only. The Java application does not load `.env` files; define the variables in the operating system environment before launching the app.

## Local demo

The Windows app image built by `package-windows.ps1` starts in demo mode. Use `demo@takeanote.local` with password `demo2026`, or select **Explore demo** on the login screen. Demo mode uses an H2 database held only in memory, populated with fictional sample records. Changes are available only for the current app session and are discarded when it closes. Demo login is not accepted unless demo mode is enabled, and demo mode does not connect to a configured PostgreSQL database or send scheduled email reminders.

For a local Maven run, set `TAKEANOTE_DEMO_MODE=true` in the process environment. Do not use demo mode to access or modify production data.

The credential files previously present in the local workspace should be considered exposed. Revoke and replace the Gemini API key, email app password, and database credentials before publishing or deploying the project. Removing local files does not revoke credentials or remove them from any external copy or history.
