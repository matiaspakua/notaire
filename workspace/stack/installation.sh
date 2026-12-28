#!/bin/bash
# Who owns the data of a Notaire installation (#2612, ADR-042).
# Sourced by start.sh, stop.sh and .cursor/start.sh. A Docker error is never
# read as "no installation".

INSTALLATION_PROD_CMD='docker compose -f docker-compose.prod.yml --env-file .env up -d --build'
INSTALLATION_ROW=""
INSTALLATION_REASON=""
INSTALLATION_VOLUME=""
INSTALLATION_FOUND_VOLUME=""

installation_project_name() {
    local path="${1:-.}"
    local base cleaned
    base="$(basename "$path")"
    cleaned="$(printf '%s' "$base" | tr '[:upper:]' '[:lower:]' | tr -cd 'a-z0-9_-')"
    cleaned="${cleaned#"${cleaned%%[!_-]*}"}"
    if [ -z "$cleaned" ]; then
        printf 'notaire\n'
    else
        printf '%s\n' "$cleaned"
    fi
}

installation_env_value() {
    local file="$1" key="$2"
    [ -f "$file" ] || return 0
    grep -E "^${key}=" "$file" 2>/dev/null | tail -1 | cut -d= -f2- | tr -d '\r'
}

installation_is_parallel() {
    local project="$1"
    if [ -n "${COMPOSE_PROJECT_NAME:-}" ] && [ "$COMPOSE_PROJECT_NAME" != "notaire" ]; then
        return 0
    fi
    if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
        local git_dir common
        git_dir="$(git rev-parse --path-format=absolute --git-dir 2>/dev/null || true)"
        common="$(git rev-parse --path-format=absolute --git-common-dir 2>/dev/null || true)"
        if [ -n "$git_dir" ] && [ -n "$common" ] && [ "$git_dir" != "$common" ]; then
            return 0
        fi
    fi
    return 1
}

installation_docker_ok() {
    docker info >/dev/null 2>&1 || return 1
    docker volume ls -q >/dev/null 2>&1 || return 1
    docker ps -a --format '{{.Names}}' >/dev/null 2>&1 || return 1
    docker inspect --help >/dev/null 2>&1 || return 1
    return 0
}

installation_volume_names() {
    docker volume ls -q
}

installation_volume_exists() {
    local name="$1" listed
    listed="$(installation_volume_names)" || return 2
    printf '%s\n' "$listed" | grep -qx "$name"
}

# Inspect one listed object. 0 ok (INSTALLATION_INSPECT), 1 vanished, 2 Docker error.
# A failed inspect is absent only when a fresh list answers and the name is gone.
installation_inspect_listed() {
    local kind="$1" name="$2"
    shift 2
    local out listed
    INSTALLATION_INSPECT=""
    if [ "$kind" = "volume" ]; then
        if out="$(docker volume inspect "$name" "$@")"; then
            INSTALLATION_INSPECT="$out"
            return 0
        fi
        listed="$(installation_volume_names)" || return 2
        if printf '%s\n' "$listed" | grep -qx "$name"; then
            return 2
        fi
        return 1
    fi
    if out="$(docker inspect "$name" "$@")"; then
        INSTALLATION_INSPECT="$out"
        return 0
    fi
    listed="$(installation_container_names)" || return 2
    if printf '%s\n' "$listed" | grep -qx "$name"; then
        return 2
    fi
    return 1
}

installation_volume_label() {
    local name="$1" key="$2" json rc
    installation_inspect_listed volume "$name" --format '{{json .Labels}}'
    rc=$?
    [ "$rc" -eq 0 ] || return "$rc"
    json="$INSTALLATION_INSPECT"
    python3 -c 'import json,sys
raw=sys.argv[1]
key=sys.argv[2]
try:
    labels=json.loads(raw) if raw and raw != "null" else {}
except json.JSONDecodeError:
    labels={}
print((labels or {}).get(key,""))
' "$json" "$key"
}

installation_container_names() {
    docker ps -a --format '{{.Names}}'
}

installation_container_label() {
    local name="$1" key="$2" rc
    installation_inspect_listed container "$name" --format "{{index .Config.Labels \"$key\"}}"
    rc=$?
    [ "$rc" -eq 0 ] || return "$rc"
    printf '%s\n' "$INSTALLATION_INSPECT"
}

installation_container_mounts() {
    local name="$1" rc
    installation_inspect_listed container "$name" --format '{{range .Mounts}}{{.Name}} {{end}}'
    rc=$?
    [ "$rc" -eq 0 ] || return "$rc"
    printf '%s\n' "$INSTALLATION_INSPECT"
}

installation_says_production() {
    local name="$1" env_label files rc
    env_label="$(installation_container_label "$name" "environment")"
    rc=$?
    if [ "$rc" -eq 1 ]; then
        return 3
    fi
    [ "$rc" -eq 0 ] || return 2
    files="$(installation_container_label "$name" "com.docker.compose.project.config_files")"
    rc=$?
    if [ "$rc" -eq 1 ]; then
        return 3
    fi
    [ "$rc" -eq 0 ] || return 2
    [ "$env_label" = "production" ] && return 0
    case "$files" in
        *docker-compose.prod.yml*) return 0 ;;
    esac
    return 1
}

installation_is_development_container() {
    local name="$1" project="$2" cproj files rc
    cproj="$(installation_container_label "$name" "com.docker.compose.project")"
    rc=$?
    if [ "$rc" -eq 1 ]; then
        return 3
    fi
    [ "$rc" -eq 0 ] || return 2
    files="$(installation_container_label "$name" "com.docker.compose.project.config_files")"
    rc=$?
    if [ "$rc" -eq 1 ]; then
        return 3
    fi
    [ "$rc" -eq 0 ] || return 2
    [ "$cproj" = "$project" ] || return 1
    case ",$files," in
        *docker-compose.yml*) return 0 ;;
    esac
    local part
    IFS=',' read -r -a parts <<< "$files"
    for part in "${parts[@]}"; do
        part="${part##*/}"
        [ "$part" = "docker-compose.yml" ] && return 0
    done
    return 1
}

installation_configured_names() {
    printf '%s\n' \
        "${NOTAIRE_POSTGRES_CONTAINER_NAME:-notary-postgres}" \
        "${NOTAIRE_BACKEND_CONTAINER_NAME:-notary-backend}" \
        "${NOTAIRE_FRONTEND_CONTAINER_NAME:-notaire-frontend}" \
        "${NOTAIRE_PGADMIN_CONTAINER_NAME:-notary-pgadmin}" \
        "notary-reverse-proxy"
}

installation_q_projects() {
    local project="$1" repo="${2:-.}"
    local typed resolved env_name
    typed="$(installation_project_name "$repo")"
    resolved="$(installation_project_name "$(cd "$repo" && pwd -P)")"
    env_name="$(installation_env_value "$repo/.env" COMPOSE_PROJECT_NAME)"
    for name in "$typed" "$resolved" "$env_name"; do
        [ -n "$name" ] || continue
        [ "$name" = "$project" ] && continue
        printf '%s\n' "$name"
    done | awk 'NF && !seen[$0]++'
}

installation_refuse() {
    INSTALLATION_ROW="$1"
    INSTALLATION_REASON="$2"
    return 1
}

installation_identify() {
    local project="$1" action="$2" repo="${3:-.}"
    local volumes containers name q marker data label mounts cproj
    local parallel=0
    INSTALLATION_ROW=""
    INSTALLATION_REASON=""
    INSTALLATION_VOLUME="${project}_postgres_data"
    INSTALLATION_FOUND_VOLUME=""

    if ! installation_docker_ok; then
        installation_refuse a "Docker did not answer the installation check"
        return 1
    fi

    volumes="$(installation_volume_names)" || {
        installation_refuse a "Docker did not answer the installation check"
        return 1
    }
    containers="$(installation_container_names)" || {
        installation_refuse a "Docker did not answer the installation check"
        return 1
    }

    if installation_is_parallel "$project"; then
        parallel=1
    fi

    # Row b: production of project P
    if printf '%s\n' "$volumes" | grep -qx "${project}_production_marker"; then
        INSTALLATION_FOUND_VOLUME="${project}_production_marker"
        installation_refuse b "This is a production installation (${project}_production_marker). Nothing was changed. Start it with: $INSTALLATION_PROD_CMD"
        return 1
    fi
    case "${COMPOSE_FILE:-}" in
        *docker-compose.prod.yml*)
            installation_refuse b "COMPOSE_FILE names the production file. Nothing was changed. Start it with: $INSTALLATION_PROD_CMD"
            return 1
            ;;
    esac

    local configured
    configured="$(installation_configured_names)"
    while IFS= read -r name; do
        [ -n "$name" ] || continue
        installation_says_production "$name"
        prod_rc=$?
        if [ "$prod_rc" -eq 3 ]; then
            continue
        fi
        if [ "$prod_rc" -eq 2 ]; then
            installation_refuse a "Docker did not answer the installation check"
            return 1
        fi
        if [ "$prod_rc" -eq 0 ]; then
            cproj="$(installation_container_label "$name" "com.docker.compose.project")"
            label_rc=$?
            if [ "$label_rc" -eq 1 ]; then
                continue
            fi
            if [ "$label_rc" -ne 0 ]; then
                installation_refuse a "Docker did not answer the installation check"
                return 1
            fi
            mounts="$(installation_container_mounts "$name")"
            mount_rc=$?
            if [ "$mount_rc" -eq 1 ]; then
                continue
            fi
            if [ "$mount_rc" -ne 0 ]; then
                installation_refuse a "Docker did not answer the installation check"
                return 1
            fi
            if [ "$cproj" = "$project" ] \
                || printf '%s' "$mounts" | grep -qw "${project}_postgres_data" \
                || printf '%s\n' "$configured" | grep -qx "$name"; then
                installation_refuse b "This is a production installation. Nothing was changed. Start it with: $INSTALLATION_PROD_CMD"
                return 1
            fi
        fi
    done <<< "$containers"

    # Row b2: production of this checkout under another project name
    while IFS= read -r q; do
        [ -n "$q" ] || continue
        if printf '%s\n' "$volumes" | grep -qx "${q}_production_marker"; then
            INSTALLATION_FOUND_VOLUME="${q}_production_marker"
            installation_refuse b2 "This checkout has a production installation in volume ${q}_production_marker. Nothing was changed. Start it with: $INSTALLATION_PROD_CMD"
            return 1
        fi
        while IFS= read -r name; do
            [ -n "$name" ] || continue
            installation_says_production "$name"
            prod_rc=$?
            if [ "$prod_rc" -eq 3 ]; then
                continue
            fi
            if [ "$prod_rc" -eq 2 ]; then
                installation_refuse a "Docker did not answer the installation check"
                return 1
            fi
            if [ "$prod_rc" -eq 0 ]; then
                cproj="$(installation_container_label "$name" "com.docker.compose.project")"
                label_rc=$?
                if [ "$label_rc" -eq 1 ]; then
                    continue
                fi
                if [ "$label_rc" -ne 0 ]; then
                    installation_refuse a "Docker did not answer the installation check"
                    return 1
                fi
                mounts="$(installation_container_mounts "$name")"
                mount_rc=$?
                if [ "$mount_rc" -eq 1 ]; then
                    continue
                fi
                if [ "$mount_rc" -ne 0 ]; then
                    installation_refuse a "Docker did not answer the installation check"
                    return 1
                fi
                if [ "$cproj" = "$q" ] || printf '%s' "$mounts" | grep -qw "${q}_postgres_data"; then
                    INSTALLATION_FOUND_VOLUME="${q}_postgres_data"
                    installation_refuse b2 "This checkout has a production installation in volume ${q}_postgres_data. Nothing was changed. Start it with: $INSTALLATION_PROD_CMD"
                    return 1
                fi
            fi
        done <<< "$containers"
        if [ "$parallel" -eq 0 ] && printf '%s\n' "$volumes" | grep -qx "${q}_postgres_data"; then
            label="$(installation_volume_label "${q}_postgres_data" "notaire.installation")"
            label_rc=$?
            if [ "$label_rc" -eq 1 ]; then
                continue
            fi
            if [ "$label_rc" -ne 0 ]; then
                installation_refuse a "Docker did not answer the installation check"
                return 1
            fi
            if [ "$label" != "development" ]; then
                INSTALLATION_FOUND_VOLUME="${q}_postgres_data"
                installation_refuse b2 "This checkout has a production installation in volume ${q}_postgres_data. Nothing was changed. Start it with: $INSTALLATION_PROD_CMD"
                return 1
            fi
        fi
    done <<< "$(installation_q_projects "$project" "$repo")"

    data="${project}_postgres_data"
    if ! printf '%s\n' "$volumes" | grep -qx "$data"; then
        INSTALLATION_ROW=c
        INSTALLATION_REASON="no data volume yet"
        return 0
    fi

    label="$(installation_volume_label "$data" "notaire.installation")"
    label_rc=$?
    if [ "$label_rc" -eq 1 ]; then
        INSTALLATION_ROW=c
        INSTALLATION_REASON="no data volume yet"
        return 0
    fi
    if [ "$label_rc" -ne 0 ]; then
        installation_refuse a "Docker did not answer the installation check"
        return 1
    fi
    if [ "$label" = "development" ]; then
        INSTALLATION_ROW=d
        INSTALLATION_REASON="development"
        return 0
    fi

    # Parallel stacks and linked worktrees keep their own unlabelled volume.
    if [ "$parallel" -eq 1 ]; then
        INSTALLATION_ROW=d
        INSTALLATION_REASON="development"
        return 0
    fi

    local saw_dev=0
    while IFS= read -r name; do
        [ -n "$name" ] || continue
        mounts="$(installation_container_mounts "$name")"
        mount_rc=$?
        if [ "$mount_rc" -eq 1 ]; then
            continue
        fi
        if [ "$mount_rc" -ne 0 ]; then
            installation_refuse a "Docker did not answer the installation check"
            return 1
        fi
        if printf '%s' "$mounts" | grep -qw "$data"; then
            installation_is_development_container "$name" "$project"
            dev_rc=$?
            if [ "$dev_rc" -eq 3 ]; then
                continue
            fi
            if [ "$dev_rc" -eq 2 ]; then
                installation_refuse a "Docker did not answer the installation check"
                return 1
            fi
            if [ "$dev_rc" -eq 0 ]; then
                saw_dev=1
            fi
        fi
    done <<< "$containers"

    if [ "$saw_dev" -eq 1 ] || printf '%s\n' "$volumes" | grep -qx "${project}_development_marker"; then
        INSTALLATION_ROW=e
        INSTALLATION_REASON="probably development"
        if [ "$action" = "reset" ]; then
            installation_refuse e "The data in volume $data cannot be identified as a labelled development installation. Nothing was changed."
            return 1
        fi
        return 0
    fi

    if [ "$action" = "stop" ]; then
        INSTALLATION_ROW=f
        INSTALLATION_REASON="unknown"
        return 0
    fi
    installation_refuse f "The data in volume $data cannot be identified. Nothing was changed."
    return 1
}

installation_create_volume() {
    local project="$1"
    docker volume create \
        --label "notaire.installation=development" \
        --label "com.docker.compose.project=${project}" \
        --label "com.docker.compose.volume=postgres_data" \
        "${project}_postgres_data" >/dev/null
}

installation_create_dev_marker() {
    local project="$1" rc=0
    installation_volume_exists "${project}_development_marker" || rc=$?
    if [ "$rc" -eq 0 ]; then
        return 0
    fi
    if [ "$rc" -eq 2 ]; then
        return 2
    fi
    docker volume create "${project}_development_marker" >/dev/null
}
