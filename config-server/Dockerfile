# L'HISTOIRE : on met le Config Server dans une boite, prete a marcher sur n'importe quel PC.
#   Etape 1 : on cuisine (Maven compile le code)
#   Etape 2 : on garde seulement le plat fini (le .jar), pas la cuisine

# Etape 1 : compilation avec Maven (Java 21)
# Image avec Maven et Java 21 : sert a compiler
FROM maven:3.9-eclipse-temurin-21 AS build
# Le dossier de travail dans le conteneur
WORKDIR /app
# Copie la liste des dependances
COPY pom.xml .
# Telecharge les dependances
RUN mvn -B dependency:go-offline
# Copie le code
COPY src ./src
# Fabrique le fichier .jar (sans relancer les tests)
RUN mvn -B package -DskipTests

# Etape 2 : image finale legere
# Image legere avec Java seulement : sert a executer
FROM eclipse-temurin:21-jre-alpine
# Le dossier de travail dans le conteneur
WORKDIR /app
# Prend le .jar fabrique a l'etape 1
COPY --from=build /app/target/*.jar app.jar
# Le port utilise par le service
EXPOSE 8888
# La commande lancee au demarrage du conteneur
ENTRYPOINT ["java", "-jar", "app.jar"]
