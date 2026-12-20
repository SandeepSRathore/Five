# Five — personal assistants with Spring AI

Five runs five assistants on a Mac through one Spring Boot application. Open the [local dashboard](http://127.0.0.1:8787/) to run an assistant, check its status or read its latest report. All five use the same local Ollama model. You review the output before acting on it.

**Verified on 20 December 2026.** A blank-input Gmail run completed at 9:28 PM IST and produced a report. Tech research saved a report with sources. Job scout returned no matching listings in its sample. Live Java and LinkedIn output and unattended overnight operation remain unverified. The Maven build and three automated tests passed with simulated sources and model responses.

## Dashboard screenshots

These screenshots show the Five dashboard with fictional inputs and illustrative responses. The same short Java example appears in the quick start below.

![Java developer reviewing an empty-array case and suggesting a guard clause and JUnit assertion](docs/screenshots/developer.png)

<details>
<summary>Email assistant · Find a deadline and draft a reply</summary>

![Release request with a noon deadline, action items and a suggested reply](docs/screenshots/email.png)

</details>

<details>
<summary>Job scout · Compare two remote openings</summary>

![Two Java roles ranked by location eligibility and salary information](docs/screenshots/jobs.png)

</details>

<details>
<summary>Tech research · Turn headlines into engineering questions</summary>

![Three headlines with practical follow-ups for Java, Spring AI and PostgreSQL](docs/screenshots/research.png)

</details>

<details>
<summary>LinkedIn writer · Draft a post about interview feedback</summary>

![Short draft showing how to give a candidate specific feedback](docs/screenshots/linkedin.png)

</details>

## Start on this Mac

The project is in `~/Downloads/Five`. Java 25, Maven and Ollama with `qwen3:1.7b` were present during setup. The project targets Java 21 and uses Spring Boot 4.1.2 and Spring AI 2.0.0. No OpenAI API key or database is required.

**For the existing Gmail setup**, start Ollama and run `team.Five` with the same IntelliJ run configuration that passed the Gmail test. The Terminal launcher does not inherit IntelliJ's environment variables. Start only one copy of Five at a time.

**For a Terminal launch**, run the following in zsh. Without Gmail variables, the email assistant still accepts pasted text.

```zsh
cd ~/Downloads/Five
zsh Start.command
```

The launcher starts Ollama if needed, checks for the model, builds a missing JAR and opens the dashboard. On a fresh machine, install Java 21+, Maven 3.9+ and Ollama, start Ollama and run `ollama pull qwen3:1.7b` first.

**Try it.** Select **Java developer**, paste the following request and click **Run agent**. Wait for **Done** and check the timestamp under **Last successful result**.

> Review this method for empty input and propose a JUnit test. `int first(int[] a) { return a[0]; }`

**Keep it running.** The Mac must be awake with the Java process running. The browser can close. Stop with Control-C in Terminal or Stop in IntelliJ. Five has no automatic login startup or catch-up for missed runs. For continuous operation, use an always-on host and keep the dashboard private.

## What each assistant does

All times use Asia/Kolkata (IST). Blank input selects the automatic source. Pasted text replaces that source for the current run.

| Assistant | Schedule | Input and output |
|---|---|---|
| Email assistant | Top of every hour when configured | Reads up to six unread messages from the latest 40 in Gmail. Uses sender, subject and plain-text excerpts of up to 650 characters. Prioritizes actions and drafts replies. |
| Job scout | 7:00 AM daily | Filters Remotive's Java search for Java, Spring or JVM titles and potentially eligible locations. Ranks up to ten candidates for an India-based full-stack lead with ten years of experience. Prefers ₹50 lakh or more if disclosed. |
| Tech research | 7:30 AM daily | Selects up to three relevant items from 20 recent Hacker News headlines with more than ten points, using Algolia. It does not read the full articles. |
| LinkedIn writer | 8:30 AM daily | Drafts a three- or four-line post using today's automatic public research summary if available. Otherwise it rotates through engineering and hiring topics. |
| Java developer | On demand | Requires a task or code snippet. Suggests an implementation or fix and a focused test. It has no repository access and cannot run the proposed code. |

Verify job eligibility, salary, links, technical claims and suggested replies. Nothing automatically sends mail, submits applications, publishes posts or changes a repository.

## Gmail setup and verification

The verified setup uses a Google app password with Gmail IMAPS. The application opens the inbox in read-only mode. It skips attachments and HTML-only message bodies. A Google app password is a sensitive credential even though the application reads only.

1. Enable two-step verification for an eligible Google account and generate a dedicated [Google app password](https://myaccount.google.com/apppasswords). See [Google's account guidance](https://support.google.com/accounts/answer/185833) if the option is unavailable.
2. In IntelliJ, open **Run → Edit Configurations → Five → Environment variables**. Set `GMAIL_USER` to the full email address and `GMAIL_APP_PASSWORD` to the generated 16-character password with grouping spaces removed. Keep the configuration private.
3. Apply the changes, stop the existing process and start the same configuration again. A running JVM keeps its original environment.
4. Select **Email assistant**, clear the text box and click **Run agent**. A fresh **Done** result confirms the inbox check completed. **Ready** only indicates that the app sees both variables. A pasted email bypasses Gmail.

During setup, removing spaces and restarting preceded the successful test. The generic error message did not establish the exact cause of the earlier failures.

For a temporary Terminal session with Gmail enabled, use the block below instead of the simple launcher command. The password is hidden during entry. The variables leave scope when the subshell ends.

```zsh
cd ~/Downloads/Five
(
  read "GMAIL_USER?Gmail address: "
  read -rs "GMAIL_APP_PASSWORD?Google app password without spaces: "
  echo
  export GMAIL_USER GMAIL_APP_PASSWORD
  zsh Start.command
)
```

Do not put credentials in chat, source code, shared run configurations or Git. IntelliJ may store environment values in local project metadata. Exclude `.idea/` and `reports/` when sharing the project. Revoke the app password if exposed.

## How Five works

The dashboard and Spring scheduler submit work to a single queue. One model request runs at a time. A second request for an assistant already working is ignored. Each role has a fixed system prompt and Java code selects its source. The only automatic handoff is from public research to LinkedIn. That summary stays in memory until restart and is used only on the same IST date. Pasted research, emails and code do not enter this handoff.

| File | What to change |
|---|---|
| `src/main/java/team/Five.java` | Role prompts, salary preference, fallback topics, time zone, schedules, queue and report handling |
| `src/main/java/team/Sources.java` | Gmail retrieval, Remotive filters and Hacker News query |
| `src/main/resources/application.properties` | Server, model, token limits, timeouts and scheduler settings |
| `src/main/resources/static/index.html` | Dashboard controls and help text |
| `Start.command` | macOS launch checks and browser opening |
| `pom.xml` and `src/test/java/team/FiveTest.java` | Dependencies, build and tests |

The dashboard binds to `127.0.0.1:8787`. Ollama uses `127.0.0.1:11434`. To change the dashboard port, update the server configuration, host checks in `Five.java` and launcher URLs together. To change schedules, update both the Spring cron annotations and their display labels. To switch models, set `TEAM_MODEL` to an installed Ollama model name before startup. Defaults are an 8,192-token context and up to 1,400 generated tokens.

After editing code or resources, stop Five and rebuild. The launcher reuses an existing JAR.

```zsh
cd ~/Downloads/Five
mvn test
mvn package
zsh Start.command
```

The tests cover routing, request guards and job filtering. They do not verify real credentials, external feeds or model quality.

## Reports and privacy

The working directory contains `reports/email.txt`, `reports/jobs.txt`, `reports/developer.txt`, `reports/research.txt` and `reports/linkedin.txt`. Each successful run replaces that role's previous report, including when a search has no matches. A failure leaves the last successful report visible. Always compare the status and timestamp.

Reports are local, unencrypted text. The dashboard has no authentication and exposes reports to local clients. Use it on a trusted machine, keep it on loopback and avoid pasting sensitive code or credentials. Gmail and public feeds require internet access. Model inference runs locally.

## Troubleshooting

| Symptom | What to check |
|---|---|
| Dashboard offline or port busy | Check the Java process and port 8787. Stop duplicate launches. |
| Paste only | The running process lacks at least one Gmail variable. Verify the launch method and restart. |
| Source unavailable | Check network access and the relevant provider. For Gmail, verify the account and app password. This message alone cannot distinguish authentication, network and parsing failures. |
| Working for a while | Other jobs may be queued. Check Ollama and local resource usage. |
| Model unavailable or empty reply | Run `ollama list`, verify the selected model and check that Ollama is running. |
| No matching items | The sampled messages or jobs yielded no eligible results. Check the source limits above. |
| Old result after an edit | Check the report timestamp, rebuild the JAR and restart the intended launch configuration. |

## Possible next steps

Add more precise connection diagnostics, move prompts and schedules into configuration, add optional report history and introduce a manager that delegates tasks dynamically. GitHub integration, Telegram notifications, persistent memory and automatic startup are future enhancements.
