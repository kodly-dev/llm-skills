---
name: redis
description: "Add and use Redis in the apps that Kodly generates. Use when a story needs a cache, shared short-lived data, a rate limit or a counter across server copies, when code reads REDIS_URL, or when a test reports a missing or unsafe REDIS_URL_TEST."
---

# Redis in generated apps

## Decide if the app needs it

Redis is one more service that the customer must supply, pay for and operate. Use it only when the
story needs one of these:

- a cache for a read that is measured or known to be slow;
- short-lived data that several copies of the API must share, such as a rate limit.

Do not add Redis for data that must survive. Keep that in the main database. Do not add it because
a cache could help later. Prefer an index or a better query first.

Blueprint records the choice in the plan: what is stored, how long it lives, what removes it, and
what the app does when Redis is down.

## Settings

| Name | Purpose |
| --- | --- |
| `REDIS_URL` | The Redis of the app, `redis://` or `rediss://` with the database number, for example `/0` |
| `REDIS_URL_TEST` | A different server or database number for the tests, for example `/1` |

Kodly does not supply a Redis server. The user adds both values as project secrets. Refer to the
names only. Never ask for a value in chat. If a value is missing, report its name and stop the
checks that need it. Do not replace Redis with a mock to make a check pass.

## Rules for every stack

1. Give every key a time to live. A key without one stays until somebody removes it.
2. Start each key with the feature, then the record: `orders:summary:42`. Add the tenant or the user
   when the data belongs to one. A missing tenant in a key shows one customer the data of another.
3. Remove or replace the cached value in the same change that updates the record.
4. The app must work when a cache is empty or down. Set a short timeout, read from the main database
   and log the error. A rate limit needs its own decision: allow or refuse when Redis is down.
5. Do not cache passwords, tokens or access decisions.
6. Tests must use `REDIS_URL_TEST`. Never remove or weaken the test guard, and never run
   `FLUSHALL` or `FLUSHDB`. Remove only the keys that the test created.

## Follow the file for the stack

| Stack | File |
| --- | --- |
| Spring Boot (Kodly skeleton) | [spring.md](spring.md) |

If the stack has no file here, use the rules above and the official client of that stack. Say in
your report that Kodly has no tested setup for it. Do not copy the Java files.
