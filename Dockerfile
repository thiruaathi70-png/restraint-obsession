
# Stage 1: Build Java WAR application
FROM maven:3.8.8-eclipse-temurin-8 AS build

WORKDIR /workspace

COPY Backend ./Backend
COPY Frontend ./Frontend

WORKDIR /workspace/Backend

RUN mvn clean package -DskipTests

# Stage 2: Run application using Tomcat 9
FROM tomcat:9.0-jre8-temurin

ENV PORT=10000

RUN sed -i 's/port="8080"/port="10000"/' \
    /usr/local/tomcat/conf/server.xml && \
    sed -i 's|</Host>|<Valve className="org.apache.catalina.valves.RemoteIpValve" protocolHeader="x-forwarded-proto" /></Host>|' \
    /usr/local/tomcat/conf/server.xml

COPY --from=build \
    /workspace/Backend/target/RESTRAINT_OBSESSION.war \
    /usr/local/tomcat/webapps/ROOT.war

EXPOSE 10000

CMD ["catalina.sh", "run"]
