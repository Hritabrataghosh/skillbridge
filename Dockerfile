# SkillBridge — one container that serves BOTH the Java API and the React build.
# Build locally:  docker build -t skillbridge .  &&  docker run -p 8080:8080 -e MONGODB_URI="..." skillbridge

# ---------- stage 1: compile the Java sources (driver jars are vendored in lib/) ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY lib ./lib
COPY src ./src
RUN find src -name "*.java" > sources.txt \
 && javac -cp "lib/*" -d out @sources.txt

# ---------- stage 2: build the React front-end ----------
FROM node:20-alpine AS web
WORKDIR /web
COPY web/package.json web/package-lock.json ./
RUN npm ci
COPY web/ ./
# Optional: point the UI at a Java API running on another host
ARG VITE_API_BASE=""
ENV VITE_API_BASE=$VITE_API_BASE
RUN npm run build

# ---------- stage 3: runtime ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/out ./out
COPY --from=build /app/lib ./lib
COPY --from=web /web/dist ./web/dist
COPY data ./data

ENV PORT=8080
EXPOSE 8080
# ApiServer reads the port from argv[1]; ${PORT} is what Render/Railway/Fly inject
CMD ["sh", "-c", "java -cp \"out:lib/*\" com.skillbridge.web.ApiServer ${PORT:-8080}"]
