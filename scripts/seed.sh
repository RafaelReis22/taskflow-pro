#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

API_BASE_URL="${TASKFLOW_API_BASE_URL:-http://localhost:8080}"
DEMO_EMAIL="${DEMO_EMAIL:-demo@taskflowpro.com.br}"
DEMO_PASSWORD="${DEMO_PASSWORD:-DemoPass123!}"
ORG_NAME="${ORG_NAME:-Taskflow Pro Demo}"
PROJECT_NAME="${PROJECT_NAME:-Lançamento SaaS}"
PROJECT_SLUG="${PROJECT_SLUG:-lancamento-saas}"
PROJECT_DESCRIPTION="${PROJECT_DESCRIPTION:-Projeto demo para validar onboarding e fluxo comercial}"

python3 - "$API_BASE_URL" "$DEMO_EMAIL" "$DEMO_PASSWORD" "$ORG_NAME" "$PROJECT_NAME" "$PROJECT_SLUG" "$PROJECT_DESCRIPTION" <<'PY'
import json
import sys
import urllib.error
import urllib.parse
import urllib.request
from http import cookiejar

base_url, email, password, org_name, project_name, project_slug, project_description = sys.argv[1:]

class JsonOpener(urllib.request.OpenerDirector):
    pass

cookie_jar = cookiejar.CookieJar()
opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cookie_jar))


def request_json(method, path, payload=None, use_opener=False):
    data = None
    headers = {}
    if payload is not None:
        data = json.dumps(payload).encode("utf-8")
        headers["Content-Type"] = "application/json"

    request = urllib.request.Request(base_url + path, data=data, headers=headers, method=method)
    target = opener if use_opener else urllib.request.build_opener()
    try:
        with target.open(request) as response:
            body = response.read().decode("utf-8")
            return response.status, json.loads(body) if body else None
    except urllib.error.HTTPError as exc:
        body = exc.read().decode("utf-8")
        raise RuntimeError(f"{method} {path} failed with {exc.code}: {body}") from exc


def try_register():
    payload = {
        "firstName": "Demo",
        "lastName": "User",
        "email": email,
        "password": password,
    }
    try:
        request_json("POST", "/api/v1/auth/register", payload)
    except RuntimeError as exc:
        if "409" in str(exc) or "400" in str(exc) or "already" in str(exc).lower():
            return
        raise


def login():
    payload = {"email": email, "password": password}
    status, body = request_json("POST", "/api/v1/auth/login", payload)
    if status != 200:
        raise RuntimeError(f"login failed: {body}")
    return body


def create_organization():
    payload = {"name": org_name}
    status, body = request_json("POST", "/api/v1/organizations", payload, use_opener=True)
    if status != 201:
        raise RuntimeError(f"organization creation failed: {body}")
    return body["data"]


def create_project(org_id):
    payload = {
        "name": project_name,
        "slug": project_slug,
        "description": project_description,
        "visibility": "PRIVATE",
    }
    status, body = request_json("POST", f"/api/v1/organizations/{org_id}/projects", payload, use_opener=True)
    if status != 201:
        raise RuntimeError(f"project creation failed: {body}")
    return body["data"]


def create_task(org_id, project_id, title, status):
    payload = {"title": title, "description": f"Tarefa demo criada pelo seed do TaskFlow Pro ({status})"}
    status_code, body = request_json(
        "POST",
        f"/api/v1/organizations/{org_id}/projects/{project_id}/tasks",
        payload,
        use_opener=True,
    )
    if status_code != 201:
        raise RuntimeError(f"task creation failed: {body}")
    return body["data"]


try_register()
login()
organization = create_organization()
project = create_project(organization["id"])
for title, status in [
    ("Definir onboarding inicial", "todo"),
    ("Enviar proposta comercial", "in_progress"),
    ("Revisar métricas de ativação", "done"),
]:
    create_task(organization["id"], project["id"], title, status)

print(f"Seed completed for organization {organization['name']} and project {project['name']}")
PY
