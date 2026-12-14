# Staylo — PG & Hostel Discovery Platform

A full-stack PG and Hostel discovery web application built with **React + Vite + Tailwind CSS**, **Java 17+ / Spring Boot**, and **MySQL 8.0**, powered by **Google Maps Platform** APIs.

## Project Structure

- `frontend/` — React SPA (Vite, Tailwind CSS, Framer Motion, Axios, React Router, `@vis.gl/react-google-maps`)
- `backend/` — Spring Boot REST API (`controller`, `service`, `repository`, `entity`, `dto`, `config`, `exception`, `client`)
- `database/schema.sql` — MySQL 8.0 schema for Staylo-owned data (`users`, `favourites`, `search_history`, `accommodation_claims`, `verified_accommodation_profiles`)
- `docker-compose.yml` — Containerized MySQL + Spring Boot + Nginx deployment

## Environment & Geoapify / Maps Setup

1. Copy `.env.example` to `.env` (and set `frontend/.env` for local Vite dev) and fill in:
   - `DB_USERNAME` / `DB_PASSWORD`
   - `JWT_SECRET` (256-bit random string in production)
   - `PLACES_PROVIDER=geoapify` (default; uses Geoapify Geocoding v1, Places v2, Place Details v2, and Routing v1)
   - `GEOAPIFY_API_KEY` — Your Geoapify API key for server-side Geocoding, Places, Place Details, and Routing.
   - `VITE_GEOAPIFY_API_KEY` — Your Geoapify API key for interactive Leaflet map tiles (`osm-bright`).
   - *(Optional)* Set `PLACES_PROVIDER=google` and provide `GOOGLE_MAPS_SERVER_API_KEY` / `VITE_GOOGLE_MAPS_API_KEY` if switching back to Google Places.

## Local Development

1. Ensure MySQL 8.0 is running and initialize `database/schema.sql` (or allow Hibernate `ddl-auto: update`).
2. Run the Spring Boot backend:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
3. Run the React frontend:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
4. Run tests & production build checks:
   ```bash
   cd backend && mvn test
   cd frontend && npm run build
   ```

## Docker Deployment

```bash
docker compose --env-file .env up --build -d
```
- Frontend: `http://localhost`
- Backend Health: `http://localhost:8080/api/health`
