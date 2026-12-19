# daily-briefing

A personal assistant that pulls your school and work calendars, emails and tasks
into one timeline for the day, in time order, and summarizes it. Later you can
talk to it by voice from your iPhone and Mac.

## How it is organized

- Java backend, built with Maven.
- `core` holds the logic: the shared `Item` format, the fetchers, the summary and the task functions.
- `ui` holds the interfaces. It only calls into `core`. Text comes first, voice later.
- Native Swift app for iPhone and Mac (a separate project, step 10).

## Colors

Blue tags are for anything from Microsoft (school). Orange tags are for anything
from Google (work). Our own tasks follow their label: school is blue, work is orange.

## Plan

0. Repo setup (this skeleton)
1. Google Cloud setup (work)
2. Microsoft Entra setup (school)
3. Task database (SQLite, with fields for two-way Reminders sync)
4. Fetchers: Google, Microsoft Graph, tasks
5. Summary: one briefing in time order
6. Text output with colored tags
7. Task functions: add task, complete task
8. Scheduler and push notifications
9. Hosting and web API
10. Swift app for iPhone and Mac
11. Reminders two-way sync
12. Voice layer

## Setup

1. Copy `config.example` to `config.properties` and fill in the values.
   `config.properties` is git ignored. Never commit secrets.
2. Build and test: `mvn test`
3. Run: `mvn compile exec:java -Dexec.mainClass=com.dailybriefing.ui.Main`
   (the `exec` plugin is fetched on first use)

## Commit convention

One commit per step or sub-step, for example "Add task database schema".
