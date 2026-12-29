# Front : Tomcat sert l'interface CSR (fichiers statiques), sans application Java
FROM tomcat:11.0-jre21-temurin

# webapps/csr  -> http://localhost:3000/csr/    webapps/ROOT -> http://localhost:3000/
COPY public/csr/ /usr/local/tomcat/webapps/csr/
COPY web.xml /usr/local/tomcat/webapps/csr/WEB-INF/web.xml
COPY ROOT/ /usr/local/tomcat/webapps/ROOT/

EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --start-period=20s --retries=3 \
    CMD curl -fs -o /dev/null http://localhost:8080/csr/index.html || exit 1
