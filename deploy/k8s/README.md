# Local Kubernetes deployment (kind)

This directory runs the current application locally in a single-node kind cluster.
It is a development setup, not a production topology.

## Prerequisites

- Docker Desktop (Linux containers), at least 8 GB memory
- `kubectl`
- kind v0.33.0 (this checkout has it at `.tools/bin/kind`)
- kubeconfig for this cluster: `.kube/config` (set `KUBECONFIG` to it)

## Start the cluster

```bash
export KUBECONFIG="$PWD/.kube/config"
.tools/bin/kind create cluster --name micro-platform \
  --config deploy/k8s/kind-config.yaml --wait 180s
```

The NodePorts 30080 (frontend) and 30082 (backend) are bound to localhost
ports 18080 and 18082 by the kind config.

## Build and load application images

```bash
bash deploy/k8s/build-images.sh
```

The script builds the backend using the encrypted JAR in
`mp-system/target/` and the existing `micro-platform/jre:17` base image,
builds the frontend from `mp-vue/dist` and serves it with an Nginx config
that proxies `/api/`, `/uploads/avatar/` and `/ws` to the backend service.
It imports images through `ctr images import --platform linux/arm64` because
kind v0.33.0's `load docker-image` fails with `content digest ... not found`
for these Docker Desktop archives.

The MySQL 8.0 and Redis 7 Alpine images are pulled with an arm64 platform
through the built-in mirror fallback and loaded into kind. On other
architectures, remove `--platform linux/arm64` from the pull calls.

## Deploy

```bash
bash deploy/k8s/deploy-local.sh
```

The script creates the `micro-platform-secrets` Secret with random database
and Redis passwords if it does not exist. It applies MySQL/Redis first, waits
for them, then starts the backend and frontend. Do not commit `.kube/` or
`.tools/`.

Open http://127.0.0.1:18080. The backend health endpoint is available through
the gateway at `/api/actuator/health` or directly at
http://127.0.0.1:18082/actuator/health.

## Inspect and iterate

```bash
export KUBECONFIG="$PWD/.kube/config"
kubectl -n micro-platform get pods
kubectl -n micro-platform logs deployment/micro-system -f
kubectl -n micro-platform rollout restart deployment/micro-system
```

Use `kubectl delete namespace micro-platform` to remove only the app
resources. The kind cluster keeps running until deleted.

## Reset / remove

```bash
.tools/bin/kind delete cluster --name micro-platform
```

The local host services on ports 8082/3001 remain independent of this cluster.
