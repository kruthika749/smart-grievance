RENDER MAVEN 429 FIX

1. Add settings.xml to the SAME GitHub folder as pom.xml and Dockerfile.
2. Edit Dockerfile. Immediately after the line:
       COPY pom.xml .
   add:
       COPY settings.xml /root/.m2/settings.xml
3. Keep the existing Maven build command:
       RUN mvn clean package -DskipTests
4. Commit/push these changes to the main branch. Render will redeploy.

This patch only addresses the Maven Central HTTP 429 dependency-download failure.
It does not change application code or database settings.
