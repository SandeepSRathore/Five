#!/bin/zsh
set -eu
mail_user=${GMAIL_USER:-}
mail_pass=${GMAIL_APP_PASSWORD:-}
unset GMAIL_USER GMAIL_APP_PASSWORD
cd "${0:A:h}"
umask 077
export PATH="/opt/homebrew/bin:/usr/local/bin:$PATH"
export OLLAMA_HOST=127.0.0.1:11434 OLLAMA_NO_CLOUD=1
if ! curl -fsS http://127.0.0.1:11434/api/tags >/dev/null 2>&1; then
  ollama serve >ollama.log 2>&1 &
  server=$!
  trap 'kill "$server" 2>/dev/null || true' EXIT
  for attempt in {1..30}; do
    curl -fsS http://127.0.0.1:11434/api/tags >/dev/null 2>&1 && break
    sleep 1
  done
fi
ollama show "${TEAM_MODEL:-qwen3:1.7b}" >/dev/null
if [[ ! -f target/five-1.0.jar ]]; then mvn -o package || mvn package; fi
if curl -fsS http://127.0.0.1:8787/team >/dev/null 2>&1; then
  echo "Port 8787 already in use"
  exit 1
fi
(
  for attempt in {1..45}; do
    if curl -fsS http://127.0.0.1:8787/team >/dev/null 2>&1; then
      open http://127.0.0.1:8787
      exit
    fi
    sleep 1
  done
) &
if [[ -n "$mail_user" && -n "$mail_pass" ]]; then
  export GMAIL_USER="$mail_user" GMAIL_APP_PASSWORD="$mail_pass"
fi
java -jar target/five-1.0.jar
