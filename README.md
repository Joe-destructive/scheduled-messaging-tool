# Scheduled Messaging Tool

A small Java desktop app (Swing) that schedules messages to be sent at a set time.
You write a message, pick the recipient and the send time, and the tool delivers it
when the time comes. You can see every message and its status, and cancel one that has
not been sent yet.

Built as DEPI coursework. Developed using AI tools under my direction, and tested by me.

## Screenshots

| New message | Scheduled list | Messages sent |
|---|---|---|
| ![New message](docs/01-new-message.png) | ![Scheduled list](docs/02-scheduled-list.png) | ![Messages sent](docs/03-messages-sent.png) |

## Features

- Schedule a message for a recipient at an exact date and time
- Table of all messages with status: PENDING, SENT or CANCELLED
- Cancel a pending message
- Log that shows each message the moment it is sent
- Input checks: recipient and message cannot be empty, and the time must be in the future

## How it works

| File | Role |
|---|---|
| `src/Message.java` | Data class: recipient, text, send time and status |
| `src/MessageScheduler.java` | The scheduling logic. Uses a `ScheduledExecutorService` to run a task after the right delay |
| `src/ScheduledMessagingApp.java` | The Swing window: form, table and log |
| `test/SchedulerTest.java` | Plain Java checks for the scheduler, no test library needed |

Note: "sending" means delivering the message to the log in the app. The tool does not
connect to a real messaging service such as SMS or WhatsApp.

## Run it

Needs Java 11 or newer.

```
javac -d out src/*.java
java -cp out ScheduledMessagingApp
```

The time field is filled with a time one minute from now, so you can try it right away.
Format: `yyyy-MM-dd HH:mm:ss`.

## Tests

```
javac -d out src/*.java test/*.java
java -cp out SchedulerTest
```

The checks cover: delivery after the set time, cancelling, rejecting a past time or empty
fields, and messages arriving in time order. All 11 checks pass.
