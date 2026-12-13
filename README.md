# Networkly — Professional Networking Platform (Microservices on GKE)

A professional networking backend built as **event-driven Java microservices**. It is containerized with Jib, shipped through a GitHub Actions CI/CD pipeline, and runs on **Google Kubernetes Engine**.

---

## 1. Project Overview

Networkly lets users sign up, build a professional connection graph, publish and like posts, and receive notifications when their network is active.

**Key capabilities**
- **Authentication:** signup and login with BCrypt-hashed passwords and stateless JWT access tokens.
- **Connections graph:** send, accept and reject connection requests, and list first-degree connections. Modeled as a graph in Neo4j and queried with Cypher.
- **Posts and likes:** create, read, update and delete posts; like and unlike posts; like counts and "liked by me" checks.
- **Activity notifications:** when a user posts or likes a post, their first-degree connections are notified asynchronously over Kafka.
- **Media upload:** file uploads go to Cloudinary through a dedicated uploader service.

---

## 2. Architecture / HLD

```mermaid
flowchart LR
    client(["Client"]) -->|HTTPS| ing["GKE Ingress<br/>Google Cloud HTTP(S) LB"]

    subgraph gke["GKE Cluster · networkly-platform"]
        gw["API Gateway<br/>Spring Cloud Gateway<br/>JWT validation · routing"]

        subgraph svc["Microservices (Deployments)"]
            us["User Service"]
            ps["Post Service"]
            cs["Connection Service"]
            ns["Notification Service"]
            up["Uploader Service<br/>(in-cluster)"]
        end

        kafka{{"Apache Kafka<br/>+ ZooKeeper"}}

        subgraph data["Data Layer (StatefulSets + PVCs)"]
            udb[("PostgreSQL<br/>userDB")]
            pdb[("PostgreSQL<br/>postsDB")]
            gdb[("Neo4j<br/>connection graph")]
            ndb[("PostgreSQL<br/>notificationDB")]
        end
    end

    cloud["Cloudinary<br/>media storage"]

    ing --> gw
    gw -->|"/api/v1/users"| us
    gw -->|"/api/v1/posts"| ps
    gw -->|"/api/v1/connections"| cs
    ps -.->|"OpenFeign (sync)<br/>first-degree connections"| cs

    us --> udb
    ps --> pdb
    cs --> gdb
    ns --> ndb

    us -->|user_created| kafka
    kafka -->|user_created| cs
    ps -->|"post_created · post_liked"| kafka
    kafka -->|"post_created · post_liked"| ns
    cs -->|"connection_request · connection_accept"| kafka

    up --> cloud
```

| Service | Responsibility | Data store | Messaging |
|---|---|---|---|
| **API Gateway** | Single entry point; JWT validation; path-based routing (`/api/v1/*`) | — | — |
| **User Service** | Signup and login; issues JWTs | PostgreSQL | Produces `user_created_topic` |
| **Connection Service** | Connection requests, accepts, rejects; graph queries | Neo4j | Consumes `user_created_topic`; produces `connection_request_topic`, `connection_accept_topic` |
| **Post Service** | Posts and likes; fans out activity to connections | PostgreSQL | Produces `post_create_topic`, `post_liked_topic` |
| **Notification Service** | Turns activity events into stored notifications | PostgreSQL | Consumes `post_create_topic`, `post_liked_topic` |
| **Uploader Service** | Multipart file upload to Cloudinary | Cloudinary | — |
| **Discovery Service** | Eureka registry, used for local development | — | — |

---

## 3. Tech Stack

| Layer | Technologies |
|---|---|
| **Language / Framework** | Java 17 & 21, Spring Boot 4.2, Spring Cloud 2026.0 |
| **Edge & Discovery** | Spring Cloud Gateway (reactive, WebFlux), Netflix Eureka |
| **Inter-service** | Spring Cloud OpenFeign (sync), Apache Kafka with Spring Kafka (async) |
| **Persistence** | PostgreSQL 16 (Spring Data JPA / Hibernate), Neo4j 4.4 (Spring Data Neo4j, Cypher) |
| **Security** | JJWT 0.12 (HMAC-signed JWT), Spring Security Crypto (BCrypt) |
| **Other libraries** | Bean Validation, ModelMapper, Lombok, Spring Boot Actuator, Cloudinary SDK |
| **Containerization** | Google Jib (Dockerfile-less images on `eclipse-temurin:21-jre`), Docker Hub |
| **Orchestration / Cloud** | Kubernetes, Google Kubernetes Engine (GKE), GCE Ingress, GCE Persistent Disk |
| **CI/CD** | GitHub Actions, GCP Workload Identity Federation |

---

## 4. Key Engineering Decisions

- **API Gateway as the security boundary.** A custom `AuthenticationFilter` validates the JWT once at the edge and forwards the authenticated identity as an `X-User-Id` header. It strips any `X-User-Id` sent by the client, so the identity cannot be spoofed. Downstream services read the header in a `HandlerInterceptor` and keep it in a ThreadLocal `AuthContextHolder`, so they never handle tokens themselves.
- **Service discovery that depends on the environment.** Locally, services register with **Eureka** and the gateway routes with `lb://` URIs. On Kubernetes, the `k8s` Spring profile turns Eureka off and services resolve each other through **Kubernetes Service DNS**, which leaves one less component to run in production.
- **Database per service, with the right store for each model.** Relational data (users, posts, notifications) lives in separate PostgreSQL instances. The social graph lives in **Neo4j**, where connections are `REQUESTED_TO` / `CONNECTED_TO` relationships and first-degree lookups are a single Cypher traversal.
- **Asynchronous, event-driven communication.** Cross-service side effects go through Kafka:
  - On signup, the User Service emits `UserCreated`, and the Connection Service creates the matching graph node.
  - Post and like activity becomes one event per first-degree connection, which the Notification Service consumes.
- **Hybrid sync and async calls.** The Post Service makes a **synchronous OpenFeign call** to the Connection Service to get the user's connections, then publishes events **asynchronously**. Notifications never sit on the request's critical path.
- **Consistency between the database and Kafka.** `UserCreated` is published only **after the database transaction commits** (`TransactionSynchronization.afterCommit`). A rolled-back signup therefore never creates a phantom user downstream.
- **Decoupled event contracts.** Every service owns its event DTOs. JSON type mapping (`spring.json.type.mapping`) translates the producer's class names to the consumer's own classes, so services share no library. Topics are created in code with 3 partitions, and user and connection events are keyed by user ID so each user's events stay in order.
- **Consistent API surface.** The gateway rewrites `/api/v1/{resource}/**` paths to each service's context path (`StripPrefix`). The user, post and connection services each have a `@RestControllerAdvice` global exception handler that returns a uniform `ApiError` response.

---

## 5. Development to Deployment

```mermaid
flowchart LR
    dev["Push / PR<br/>to main"] --> detect["Detect changed<br/>services<br/>(paths-filter)"]
    detect --> build["Matrix build<br/>Maven + JDK 21"]
    build --> jib["Jib image build<br/>tags: version + commit SHA"]
    jib --> hub[("Docker Hub")]
    hub --> auth["Keyless GCP auth<br/>Workload Identity Federation"]
    auth --> roll["kubectl set image<br/>+ rollout status"]
    roll --> gkeC["GKE<br/>asia-northeast1"]
```

1. **Develop:** each microservice is an independent Spring Boot Maven module in this repo, run locally with Eureka, PostgreSQL, Neo4j and Kafka.
2. **Containerize:** **Jib** builds lean, layered OCI images straight from Maven, with no Dockerfiles and no Docker daemon. Each image is tagged with the project version and the Git commit SHA, which makes builds traceable and reproducible.
3. **CI on pull requests:** only the services that changed are compiled and packaged (in parallel, through a matrix). Nothing is pushed.
4. **CD on merge to `main`:**
   - Images for the changed services are pushed to Docker Hub.
   - The workflow authenticates to GCP with **OIDC through Workload Identity Federation**, so no long-lived service-account keys are stored.
   - It updates each changed Deployment to the image tagged with the commit SHA.
   - It waits for `kubectl rollout status` to confirm a healthy rolling update before the run passes.

---

## 6. Deployment Architecture (Kubernetes on GKE)

All manifests are in [`k8s/`](k8s/).

| Resource | Usage |
|---|---|
| **Deployments** | One per microservice (`api-gateway`, `user-service`, `post-service`, `connection-service`, `notification-service`, `uploader-service`). Each sets CPU and memory requests and limits, a **startup probe**, and a **liveness probe**. |
| **Services (ClusterIP)** | A stable in-cluster DNS name on port 80 for every microservice. This replaces Eureka for discovery inside the cluster. |
| **StatefulSets** | Run the stateful tier with stable identity: 3× PostgreSQL 16, Neo4j 4.4, and Kafka with a ZooKeeper sidecar (Confluent 7.5). Each has a **headless Service** (`clusterIP: None`). |
| **Persistent storage** | `volumeClaimTemplates` give each stateful pod its own PersistentVolumeClaim on GCE Persistent Disk (`standard-rwo`), so data survives pod restarts and rescheduling. |
| **Ingress** | GKE's native `gce` Ingress provisions a **Google Cloud HTTP(S) Load Balancer** in front of the API Gateway. **Container-native load balancing** (NEG annotation) sends traffic straight to pod IPs. The gateway's `/actuator/health` readiness probe doubles as the load balancer health check. |
| **Secrets** | `jwt-secret`, shared by the gateway and user-service, and `cloudinary-secret` for the uploader are injected as environment variables through `secretKeyRef`. Neither is committed to the repo. |
| **Configuration** | Externalized through the `k8s` Spring profile (`application-k8s.*`) and container environment variables: database hosts, Kafka bootstrap servers, service URIs. |

**Request path:** Client → Cloud HTTP(S) LB (Ingress) → `api-gateway` pods (JWT check) → ClusterIP Service → microservice pods → their own StatefulSet-backed database, with events going through Kafka.
