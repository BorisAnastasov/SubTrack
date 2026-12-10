## System Architecture

![SubTrack Architecture Diagram](docs/architecture-diagram.png)

## Environment Configuration

Copy `.env.example` to `.env` in the repository root and set the credentials for your environment. The root `.env` is loaded automatically by Docker Compose, the Spring Boot backend, and the Vite frontend; it is ignored by Git.